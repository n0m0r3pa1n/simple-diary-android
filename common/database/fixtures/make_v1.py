#!/usr/bin/env python3
"""Builds databases exactly as the old app (version 1.5, Room schema 1) left them. Run from this folder."""
import os, random, sqlite3, datetime as d

DDL = ["CREATE TABLE android_metadata (locale TEXT)", "INSERT INTO android_metadata VALUES ('en_US')",
       "CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT, `text` TEXT NOT NULL, `date` INTEGER NOT NULL)",
       "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
       "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'f50486e9abedc895b212b37381872295')",
       "PRAGMA user_version = 1"]
UTC = d.timezone.utc
def ms(y, mo, da, h=0, mi=0, s=0): return int(d.datetime(y, mo, da, h, mi, s, tzinfo=UTC).timestamp() * 1000)

def make(name, rows):
    path = os.path.join("v1", name + ".db")
    if os.path.exists(path): os.remove(path)
    c = sqlite3.connect(path)
    for q in DDL: c.execute(q)
    c.executemany("INSERT INTO notes (text, date) VALUES (?, ?)", rows); c.commit(); c.execute("VACUUM"); c.close()

make("empty", [])
make("three_notes", [("# Първи ден\nНаписах си **първата** бележка.", ms(2019, 6, 1, 18, 30)), ("- хляб\n- мляко", ms(2019, 6, 2)), ("Simple English note", ms(2026, 12, 13, 9, 5))])
# The old app made an empty note every day it was opened.
make("empty_daily_notes", [("" if i % 3 else f"Ден {i}", ms(2020, 1, 1 + i, 8, 12, 44)) for i in range(30)] + [("   \n", ms(2020, 2, 1))])
make("emoji_and_long", [("Чудесен ден 🏔️👩‍👩‍👧 и „кавички“ 100% _ok_ ' \" \\", ms(2021, 3, 28, 1, 30)), ("дълъг текст с думи " * 6000, ms(2021, 3, 28, 23, 59, 59)),
                        ("| ден | час |\n|---|---|\n| пн | 8 |\n\n```\nкод\n```\n\n- [ ] задача\n- [x] готова\n~~старо~~", ms(2021, 10, 31, 3, 30))])
r = random.Random(7); words = "днес вървях до реката с Ана и пих кафе после писах дълго а вечерта четох книга walk coffee rain home".split()
make("five_thousand", [(" ".join(r.choice(words) for _ in range(r.randint(5, 60))), ms(2012, 1, 1) + i * 25 * 3600 * 1000) for i in range(5000)])
