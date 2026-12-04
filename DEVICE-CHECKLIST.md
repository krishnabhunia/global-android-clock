# Global Clock — device checklist

Checks that only a real phone can prove. Nothing here is covered by CI.
Persistence quartet where marked ⟳: act → verify → kill and reopen → verify → reboot → verify.

## D-1.0.0 (GC2)

Needs the signed APK from the merge of GC2 (signing prerequisite P1 in BACKLOG).

| SrNo. | Check | Pass when |
| --- | --- | --- |
| 1 | Install `GlobalClock_1.0.0.apk` | Installs beside Kalam; launcher shows "Global Clock" with the violet icon |
| 2 | First run | Empty card shows Add clock, Restore from a backup file and the Kalam hint |
| 3 | ⟳ Restore a Kalam clock backup | Sheet shows the right clock count; after Restore every clock, alias, order, sort and grouping matches Kalam |
| 4 | Restore a damaged or foreign file | "could not be restored" message; existing clocks unchanged |
| 5 | Add clock: search, tap a result | Timezone found, clock appears; an existing place shows "added ✓" and cannot be tapped |
| 6 | Add clock with the keyboard open | Sheet sits above the keyboard; search field visible; Search key on the keyboard runs the search |
| 7 | Every sheet (Add, Rename, Remove, Restore, messages) with the keyboard closed | Bottom quarter of the screen is empty below the buttons; buttons not hidden by the nav bar |
| 8 | ⟳ Rename, then blank the name | Alias shown; blank restores the original name |
| 9 | ⟳ Remove a clock | Only that clock goes |
| 10 | Tap card, tap group header | Card expands/collapses; header cycles ▾▾ → ▾ → ▸ → ▾ |
| 11 | ⟳ Sort and group menus | Order and grouping persist; metric sorts say "waiting for data" until weather arrives |
| 12 | Pull down on the list | Weather refreshes; spinner only while pulling |
| 13 | Settings | All five groups collapsed on open; opening one closes the other; About Me last and expanded |
| 14 | ⟳ Display +/− | Text sizes change at once and persist |
| 15 | Sun & Moon: Observational | Sunrise a few minutes earlier, sunset later than Geometric |
| 16 | Back up clocks to Downloads, uninstall, reinstall, restore | Clocks come back |
| 17 | About Me: chips, Send, LinkedIn, Facebook | Mail app opens with subject `[Global Clock 1.0.0] Feedback` and the context block; links open |
| 18 | App updates: Check GitHub | Reports "up to date" against the published 1.0.0 release |
| 19 | Next release installs over 1.0.0 | Update prompt; clocks and settings kept (same signing key) |
| 20 | Dark mode | Text readable; top bar violet |

## D-GC4 (collapsed cards, design 1.0.0.D1)

| SrNo. | Check | Pass when |
| --- | --- | --- |
| 1 | Install over 1.0.0 by hand | Installs as an update; clocks, order and settings kept |
| 2 | Collapsed cards | Name, temperature and time only; no ☀ times or daylight hours; temperature and time aligned on the right down the list |
| 3 | Long city name with the largest text size | Name shortens with "…"; temperature and time stay fully visible |
| 4 | Tap a card | Expanded card unchanged: Sun row shows rise, set and daylight hours; Moon row, weather and AQI present |
| 5 | ⟳ Settings → Display → switch On | Collapsed cards show the 1.0.0 row again; persists after restart |
| 6 | App updates → Check GitHub (on this release) | Reports "up to date"; the next release is found automatically |

## D-GC5 (renamed to Clock & Temp, design 1.1.0.D1)

| SrNo. | Check | Pass when |
| --- | --- | --- |
| 1 | On 1.1.0: Settings → App updates → Check GitHub | Offers this release; Install → Android's prompt says "Clock & Temp" and offers **Update** |
| 2 | After updating | Clocks, order and settings kept |
| 3 | Home screen and app drawer | Label reads "Clock & Temp" in full (not cut off) |
| 4 | Top bar, About Me footer | Show "Clock & Temp" |
| 5 | About Me → ✉ Send | Subject starts `[Clock & Temp <version>]` |
| 6 | Android Settings → Apps | Listed as "Clock & Temp" |
