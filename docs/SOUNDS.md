# Sounds

Every order has a horn call of its own, so it can be told by ear. Each call is one sound event with one file, so a resource pack or a later recording can replace any of them alone.

| Call | Pattern | Used for | Sound event | State |
|---|---|---|---|---|
| Rally | One sustained blast | Setting the rally point with the Muster Banner | `bannerhost:horn.rally` | Built |
| Follow captain | Two short blasts | Follow me | `bannerhost:horn.follow` | Built |
| Hold position | One short, low blast | Guard here | `bannerhost:horn.hold` | Built |
| Advance | One short, one long blast | Go there | `bannerhost:horn.go` | Built |
| Charge | Three rapid, ascending blasts | Attack this enemy | `bannerhost:horn.charge` | Built |
| Retreat | Two long, descending blasts | Fall back | `bannerhost:horn.retreat` | Built |
| Regroup | Short, short, long | Back to your places | `bannerhost:horn.regroup` | Built |
| Reinforcements | Deep, sustained blast | No such event yet | | Planned |
| Victory | Triumphant melodic call | A fight is won, see [MORALE.md](MORALE.md#victory) | `bannerhost:horn.victory` | Built |

Not every planned call has to be used in the end. A planned call is added together with the order or event that it belongs to.

## When and how far

- One call for each order that is accepted, however many soldiers obey it. An order that nobody takes makes no sound.
- **Volume** is each player's own choice: `sound.horn_volume` in the client settings, from 0 to 1. The game's own volume for players counts as well.
- **Distance** is a server setting: `army.horn_audible_distance`, 64 blocks unless changed, from 8 to 256. The call grows fainter up to that distance. It is separate from `army.horn_range`, which decides which soldiers obey.

## Replacing a call

A resource pack brings its own `assets/bannerhost/sounds.json` with only the event it wants to change, or simply a file at the same place, for example `assets/bannerhost/sounds/horn/charge.ogg`. The other calls stay as they are.

The files are original and computed from scratch for Bannerhost, under the same license as the mod. They are stand-ins until recordings replace them.

A replacement must be Ogg Vorbis and mono, or it would not fade with distance. It may only be added to this repository if its license allows passing the file on.
