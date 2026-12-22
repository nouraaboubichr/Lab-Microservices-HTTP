"""Usage: python scripts/summary.py results/eureka-20261222-120000"""
import csv, math, sys
from pathlib import Path
folder = Path(sys.argv[1])
with (folder / "summary.csv").open("w", newline="", encoding="utf-8") as out:
    writer = csv.writer(out)
    writer.writerow(["methode", "threads", "requetes", "moyenne_ms_succes", "P95_ms_succes", "debit_total_req_s", "echecs_pourcent"])
    for file in sorted(folder.glob("*.jtl")):
        with file.open(encoding="utf-8-sig", newline="") as f:
            rows = list(csv.DictReader(f))
        if not rows:
            continue
        ok = sorted(int(row["elapsed"]) for row in rows if row["success"].lower() == "true")
        span = (max(int(x["timeStamp"])+int(x["elapsed"]) for x in rows)-min(int(x["timeStamp"]) for x in rows))/1000
        mean = round(sum(ok)/len(ok),2) if ok else ""
        p95 = ok[math.ceil(.95*len(ok))-1] if ok else ""
        method, _, threads = file.stem.partition("-")
        writer.writerow([method,threads,len(rows),mean,p95,round(len(rows)/span,2) if span>0 else "",round(100*(len(rows)-len(ok))/len(rows),2)])
print(folder / "summary.csv")
