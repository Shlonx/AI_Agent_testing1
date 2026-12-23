"""Compares HebrewDate with the pyluach library (pip install pyluach)."""
import datetime
import sys

from pyluach import dates

count = 0
for line in sys.stdin:
    iso, year, month, day = line.split()
    ref = dates.GregorianDate.from_pydate(datetime.date.fromisoformat(iso)).to_heb()
    if (ref.year, ref.month, ref.day) != (int(year), int(month), int(day)):
        sys.exit(f"mismatch on {iso}: got {year}-{month}-{day}, expected {ref}")
    count += 1
print(f"{count} dates match")
