#!/usr/bin/env python3
"""Portable semantic control using this candidate's real schema in an in-memory SQLite database.

This is not an Android SQLiteOpenHelper/instrumentation run.
"""

import pathlib
import re
import sqlite3


root = pathlib.Path(__file__).resolve().parents[1]
source = root.joinpath(
    "app/src/main/java/app/fleeep/android/data/FleeepDatabase.kt"
).read_text(encoding="utf-8")
schema = re.findall(r'"""\s*(CREATE TABLE [\s\S]+?)\s*"""', source)
assert len(schema) == 3


def fixture():
    db = sqlite3.connect(":memory:")
    with db:
        db.execute("PRAGMA foreign_keys = ON")
        for statement in schema:
            db.execute(statement)
        db.execute("INSERT INTO items (id,type,title,created_at,updated_at) VALUES ('i','NOTE','original',1,1)")
        db.execute("INSERT INTO boards (id,name,created_at,updated_at) VALUES ('b','original',1,1)")
        db.execute("INSERT INTO board_items VALUES ('b','i',45.5,99.0,222.0,9)")
    return db


with fixture() as db:
    db.execute("INSERT OR REPLACE INTO items (id,type,title,created_at,updated_at) VALUES ('i','NOTE','new',1,2)")
    assert db.execute("SELECT COUNT(*) FROM board_items").fetchone() == (0,)

with fixture() as db:
    db.execute("INSERT OR REPLACE INTO boards (id,name,created_at,updated_at) VALUES ('b','new',1,2)")
    assert db.execute("SELECT COUNT(*) FROM board_items").fetchone() == (0,)

assert 'db.update("items", cv, "id = ?"' in source
assert 'db.update("boards", cv, "id = ?"' in source
assert 'CONFLICT_REPLACE' not in source
with fixture() as db:
    db.execute("UPDATE items SET title='edited' WHERE id='i'")
    db.execute("UPDATE boards SET name='renamed' WHERE id='b'")
    assert db.execute("SELECT * FROM board_items").fetchall() == [("b", "i", 45.5, 99.0, 222.0, 9)]

db = fixture()
try:
    with db:
        db.execute("UPDATE items SET title='uncommitted' WHERE id='i'")
        db.execute("INSERT INTO board_items VALUES ('nonexistent','i',1,1,200,1)")
except sqlite3.IntegrityError:
    assert db.execute("SELECT title FROM items WHERE id='i'").fetchone() == ("original",)
    assert db.execute("SELECT COUNT(*) FROM board_items").fetchone() == (1,)
else:
    raise AssertionError("Invalid placement must roll back")
print("Fleeep SQLite host: 2 original cascade counterexamples, preserved item+board positions, FK rollback")
