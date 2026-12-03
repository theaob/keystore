"""Builds the GitHub Pages site into _site/ from PRIVACY.md and the Play listing text.

Usage: python scripts/build_site.py  (needs `pip install markdown`)
"""
import html
import pathlib
import shutil

import markdown

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "_site"
LISTING = ROOT / "fastlane/metadata/android/en-US"
TEMPLATE = (ROOT / "site/template.html").read_text(encoding="utf-8")
PLAY_URL = "https://play.google.com/store/apps/details?id=com.onurbaykal.keystoremanager"
PLAY_BADGE = (
    f'<p><a class="play-badge" aria-label="Get it on Google Play" href="{PLAY_URL}">'
    '<svg viewBox="0 0 30 33" aria-hidden="true">'
    '<path d="M1.2.6 16.6 16.3 1.2 32a2 2 0 0 1-.7-1.6V2.2c0-.7.3-1.2.7-1.6Z" fill="#00d7fe"/>'
    '<path d="m21.8 21.5-5.2-5.2 5.2-5.3 6.2 3.6c1.8 1 1.8 2.6 0 3.6l-6.2 3.3Z" fill="#ffce00"/>'
    '<path d="M21.8 21.5 16.6 16.3 1.2 32c.6.6 1.5.7 2.6.1l18-10.6Z" fill="#ff3a44"/>'
    '<path d="M21.8 11 3.8.5C2.7-.1 1.8 0 1.2.6l15.4 15.7L21.8 11Z" fill="#00f076"/>'
    "</svg><span><small>Get it on</small><b>Google Play</b></span></a></p>"
)


def page(path: str, title: str, description: str, body_html: str) -> None:
    root = "../" * path.count("/")
    target = OUT / path / "index.html" if path else OUT / "index.html"
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(
        TEMPLATE.format(title=html.escape(title), description=html.escape(description), root=root, content=body_html),
        encoding="utf-8",
    )


def main() -> None:
    shutil.rmtree(OUT, ignore_errors=True)
    OUT.mkdir()
    shutil.copy(LISTING / "images/icon.png", OUT / "icon.png")

    short = (LISTING / "short_description.txt").read_text(encoding="utf-8").strip()

    privacy = markdown.markdown((ROOT / "PRIVACY.md").read_text(encoding="utf-8"))
    page("privacy/", "Privacy policy · Keystore Manager", "Privacy policy for the Keystore Manager Android app.", privacy)

    paragraphs = (LISTING / "full_description.txt").read_text(encoding="utf-8").strip().split("\n\n")
    intro = "".join(f"<p>{html.escape(p)}</p>" for p in paragraphs[:2])
    page(
        "",
        "Keystore Manager",
        short,
        f"<h1>Keystore Manager</h1><p><strong>{html.escape(short)}</strong></p>{PLAY_BADGE}{intro}"
        '<p><a href="privacy/">Privacy policy</a></p>',
    )
    (OUT / ".nojekyll").touch()
    print("Built", sorted(str(p.relative_to(OUT)) for p in OUT.rglob("*") if p.is_file()))


if __name__ == "__main__":
    main()
