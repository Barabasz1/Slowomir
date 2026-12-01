"""Interactive TUI: send text to the Słowomir app over adb and watch its voice-session state.

Requires a *debug* build of the app (it contains AdbDebugReceiver) and `adb` on PATH.

    pip install -r requirements.txt
    python slowomir_tui.py [-s SERIAL] [--adb PATH]

Input line:
    some text          -> speech *final* (same as the user having said it)
    /p some text       -> speech *partial*
    /wake              -> keyword detected (KWS -> Listening)
    /kws               -> back to keyword spotting
    /stt               -> enable speech recognition (KWS -> Listening)
    /state             -> refresh state now
    /clear             -> clear log
"""
from __future__ import annotations

import argparse
import asyncio
import base64
import json
import os
import re
import shutil
import sys
from datetime import datetime

from rich.markup import escape
from textual.app import App, ComposeResult
from textual.binding import Binding
from textual.containers import Horizontal
from textual.widgets import Footer, Header, Input, RichLog, Static

PKG = "com.zpi.slowomir"
RECEIVER = f"{PKG}/{PKG}.debug.AdbDebugReceiver"
ACTION_INPUT = f"{PKG}.debug.INPUT"
ACTION_STATE = f"{PKG}.debug.STATE"
LOG_TAGS = ["VoiceSessionManager:D", "VoiceRecognitionService:I", "AdbDebug:D"]
POLL_SECONDS = 1.5

STATE_COLORS = {
    "Stopped": "grey50",
    "Failed": "red",
    "KeywordSpotting": "yellow",
    "Listening": "green",
    "Dictating": "cyan",
    "Editing": "magenta",
    "TextProcessing": "blue",
    "IntentParsing": "blue",
    "CommandExecuting": "bright_blue",
}

RESULT_RE = re.compile(r'data="(.*)"', re.S)


class Adb:
    def __init__(self, adb: str, serial: str | None):
        self.base = [adb] + (["-s", serial] if serial else [])

    async def run(self, *args: str, timeout: float = 10) -> tuple[int, str]:
        proc = await asyncio.create_subprocess_exec(
            *self.base, *args,
            stdout=asyncio.subprocess.PIPE, stderr=asyncio.subprocess.STDOUT,
        )
        try:
            out, _ = await asyncio.wait_for(proc.communicate(), timeout)
        except asyncio.TimeoutError:
            proc.kill()
            return -1, "adb timed out"
        return proc.returncode or 0, out.decode("utf-8", "replace")

    async def broadcast(self, action: str, **extras: str) -> dict:
        args = ["shell", "am", "broadcast", "-n", RECEIVER, "-a", action]
        for key, value in extras.items():
            args += ["--es", key, value]
        code, out = await self.run(*args)
        if code != 0:
            raise RuntimeError(out.strip() or f"adb exited with {code}")
        match = RESULT_RE.search(out)
        if not match:
            raise RuntimeError(
                "No reply from app. Is a debug build installed? (" + out.strip().replace("\n", " ")[:200] + ")"
            )
        return json.loads(match.group(1))


class SlowomirTui(App):
    TITLE = "Słowomir adb console"
    CSS = """
    #state { height: 3; padding: 0 1; border: round $accent; content-align: left middle; }
    #detail { height: 1; padding: 0 2; color: $text-muted; }
    #log { border: round $primary; height: 1fr; }
    #bar { height: 3; }
    #mode { width: 12; content-align: center middle; border: round $secondary; }
    #input { width: 1fr; }
    """
    BINDINGS = [
        Binding("ctrl+p", "toggle_mode", "final/partial"),
        Binding("ctrl+w", "send_kind('wake')", "wake"),
        Binding("ctrl+k", "send_kind('kws')", "kws"),
        Binding("ctrl+t", "send_kind('stt')", "stt"),
        Binding("ctrl+r", "refresh_state", "refresh"),
        Binding("ctrl+l", "clear_log", "clear"),
        Binding("up", "history(-1)", show=False),
        Binding("down", "history(1)", show=False),
        Binding("ctrl+q", "quit", "quit"),
    ]

    def __init__(self, adb: Adb):
        super().__init__()
        self.adb = adb
        self.mode = "final"
        self.history: list[str] = []
        self.hist_pos = 0
        self.last_state: str | None = None
        self.logcat_proc: asyncio.subprocess.Process | None = None

    def compose(self) -> ComposeResult:
        yield Header()
        yield Static("state: …", id="state")
        yield Static("", id="detail")
        yield RichLog(id="log", markup=True, wrap=True, highlight=False)
        with Horizontal(id="bar"):
            yield Static("FINAL", id="mode")
            yield Input(placeholder="type text and press Enter (/wake /kws /stt /p …)", id="input")
        yield Footer()

    async def on_mount(self) -> None:
        self.query_one("#input", Input).focus()
        self.note("Connecting…")
        code, out = await self.adb.run("get-state")
        if code != 0:
            self.note(f"[red]adb: {escape(out.strip())}[/]")
            self.note("Check `adb devices` (use -s SERIAL if several are attached).")
        else:
            self.note(f"device: {out.strip()}")
        self.set_interval(POLL_SECONDS, self.poll_state)
        self.run_worker(self.tail_logcat(), exclusive=False)
        await self.poll_state()

    async def on_unmount(self) -> None:
        if self.logcat_proc and self.logcat_proc.returncode is None:
            self.logcat_proc.kill()

    # ---- output helpers -------------------------------------------------

    def log_widget(self) -> RichLog:
        return self.query_one("#log", RichLog)

    def stamp(self) -> str:
        return datetime.now().strftime("%H:%M:%S")

    def note(self, text: str) -> None:
        self.log_widget().write(f"[dim]{self.stamp()}[/] {text}")

    def show_state(self, reply: dict) -> None:
        name = reply.get("state", "?")
        color = STATE_COLORS.get(name, "white")
        self.query_one("#state", Static).update(f"state: [bold {color}]{name}[/]")
        self.query_one("#detail", Static).update(escape(reply.get("detail", "")[:300]))
        if name != self.last_state:
            if self.last_state is not None:
                self.note(f"[bold {color}]state → {name}[/]")
            self.last_state = name

    # ---- adb interaction -------------------------------------------------

    async def poll_state(self) -> None:
        try:
            self.show_state(await self.adb.broadcast(ACTION_STATE))
        except Exception as e:  # noqa: BLE001
            self.query_one("#state", Static).update("state: [red]unavailable[/]")
            self.query_one("#detail", Static).update(escape(str(e))[:300])

    async def send(self, kind: str, text: str = "") -> None:
        extras = {"kind": kind}
        if text:
            extras["b64"] = base64.b64encode(text.encode("utf-8")).decode("ascii")
        label = f"{kind}: {escape(text)}" if text else kind
        try:
            reply = await self.adb.broadcast(ACTION_INPUT, **extras)
        except Exception as e:  # noqa: BLE001
            self.note(f"[red]send failed:[/] {escape(str(e))}")
            return
        if reply.get("ok"):
            self.note(f"[bold]→ {label}[/]")
        else:
            self.note(f"[red]rejected ({label}): {escape(str(reply.get('error')))}[/]")
        await asyncio.sleep(0.25)  # let the state machine settle before reading
        await self.poll_state()

    async def tail_logcat(self) -> None:
        await self.adb.run("logcat", "-c")
        proc = await asyncio.create_subprocess_exec(
            *self.adb.base, "logcat", "-v", "time", "-s", *LOG_TAGS,
            stdout=asyncio.subprocess.PIPE, stderr=asyncio.subprocess.STDOUT,
        )
        self.logcat_proc = proc
        assert proc.stdout
        async for raw in proc.stdout:
            line = raw.decode("utf-8", "replace").rstrip()
            if not line or line.startswith("---"):
                continue
            color = "red" if " E/" in line else "yellow" if " W/" in line else "grey62"
            self.log_widget().write(f"[{color}]{escape(line)}[/]")

    # ---- actions -----------------------------------------------------------

    def refresh_mode_label(self) -> None:
        self.query_one("#mode", Static).update(self.mode.upper())

    def action_toggle_mode(self) -> None:
        self.mode = "partial" if self.mode == "final" else "final"
        self.refresh_mode_label()

    def action_send_kind(self, kind: str) -> None:
        self.run_worker(self.send(kind))

    def action_refresh_state(self) -> None:
        self.run_worker(self.poll_state())

    def action_clear_log(self) -> None:
        self.log_widget().clear()

    def action_history(self, delta: int) -> None:
        if not self.history:
            return
        self.hist_pos = max(0, min(len(self.history), self.hist_pos + delta))
        box = self.query_one("#input", Input)
        box.value = self.history[self.hist_pos] if self.hist_pos < len(self.history) else ""
        box.cursor_position = len(box.value)

    async def on_input_submitted(self, event: Input.Submitted) -> None:
        text = event.value.strip()
        event.input.value = ""
        if not text:
            return
        self.history.append(text)
        self.hist_pos = len(self.history)

        if text.startswith("/"):
            cmd, _, rest = text[1:].partition(" ")
            if cmd in ("wake", "kws", "stt"):
                await self.send(cmd)
            elif cmd in ("p", "partial"):
                await self.send("partial", rest)
            elif cmd in ("f", "final"):
                await self.send("final", rest)
            elif cmd == "state":
                await self.poll_state()
            elif cmd == "clear":
                self.action_clear_log()
            else:
                self.note(f"[red]unknown command /{escape(cmd)}[/]")
            return
        await self.send(self.mode, text)


def main() -> None:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("-s", "--serial", default=os.environ.get("ANDROID_SERIAL"))
    ap.add_argument("--adb", default=shutil.which("adb") or "adb")
    args = ap.parse_args()
    if not shutil.which(args.adb):
        sys.exit(f"adb not found: {args.adb}")
    SlowomirTui(Adb(args.adb, args.serial)).run()


if __name__ == "__main__":
    main()
