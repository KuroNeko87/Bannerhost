# Getting there without breaking anything

## Order of work

1. **Contracts only.** The package `api`, empty of behaviour. Nothing uses it.
2. **`Member`.** `Soldier` implements it. `List<Soldier>` becomes `List<Member>` in `Ranks`, `Duties`, `Flanks`, `Command`, `Battles` and the banner, one class at a time, with the affected tests after each. Order of lists, random numbers and timing stay the same. Soldiers only.
3. **Compare** with the baseline before anything new is added.
4. **`Foreign`.** From here on other entities can be members.

Steps 1 to 3 can be undone by reverting them. They change no saved data and no message.

## Saved worlds

- Foreign units get a list of their own, `Units`, in `bannerhost.dat`. Soldiers' entries are not touched, so `Soldier.FORMAT` stays 3.
- An entry keeps: person, adapter id, owner at the time, squad, last order that lasts, whether command was taken back. For display only: entity type, name, last place, health, state.
- It is saved with the world, like orders of soldiers. After a crash it may be a step behind. All combinations were tried, see [UNIT_IDENTITY.md](UNIT_IDENTITY.md#crashes).
- An entry whose adapter is missing is written back as it was read.
- A world opened with an older Bannerhost loses the squad membership of foreign units, since old versions drop lists they do not know. The units themselves belong to their mod and are safe. Soldiers lose nothing.
- The version number of the file will be read from API-2 on. A file from a newer version is copied to a backup before it is changed.
- The worlds of 0.4.0 to 0.8.1 in the tests stay, and one of 0.9.0 is added.

## Network

The message for the army screen gets new fields. Bannerhost's network version rises, so server and client need the same Bannerhost, as always.

## Other branches

`1.21.1` goes on to 1.0 without the API. The API branch takes over its changes regularly, never the other way round without approval. Forge 1.20.1 gets no API.

## Turning back

Every milestone is a tag on the branch. Merging is one decision of the maintainer at the end of API-8, or earlier for a part that he wants earlier.
