Bizora brand and interface assets

Brand assets (editable SVG with a matching PNG at native size):
  bizora-app-icon        512 x 512   App icon on a plum tile
  bizora-button-icon     128 x 128   Small icon for buttons and shortcuts
  bizora-favicon          64 x 64    Browser tab icon (simplified, no heart)
  bizora-app-title       920 x 240   App icon with the "bizora" wordmark
  bizora-name-card       900 x 260   Mark and wordmark on a transparent background
  bizora-website-header 1050 x 240   Cream banner with mark, wordmark, and tagline

The mark is a rounded "B": a sage spine, a honey upper bowl with a cream window,
and a peach lower bowl with a cream heart. It is a softened, warmer redesign of
the original Bizora logo for the cozy interface.

Palette:
  Plum   #3A2160 to #55357F   Tile, wordmark, primary actions
  Honey  #F5B94A              Upper bowl, highlights
  Peach  #EF8A6E              Lower bowl, withdrawals
  Sage   #74C2AE              Spine, deposits and positive values
  Cream  #FFF6E8 / #FBF3E6    Details, backgrounds
  Cocoa  #8C7A6B              Secondary text

The wordmark uses Nunito, falling back to Segoe UI, Helvetica Neue, or Arial,
so its appearance depends on installed fonts. To regenerate a PNG after editing
an SVG, render the SVG at its native size with a transparent background, for
example with headless Chrome:
  chrome --headless --default-background-color=00000000 --window-size=512,512 --screenshot=bizora-app-icon.png bizora-app-icon.svg

ui/             Interface icons in the Windows 11 Fluent style: 24 x 24 line
                icons using currentColor, so they follow the surrounding text
                color.
color/          Full-color item icons, 48 x 48, like File Explorer's file and
                folder icons: folder, house, package, receipt, deposit,
                withdrawal, and wallet. Folders get a ui/ icon as an emblem.

The original concept image was generated with Microsoft Copilot.
