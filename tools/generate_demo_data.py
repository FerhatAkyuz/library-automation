# -*- coding: utf-8 -*-
"""Demo veri üreticisi.

Kullanım:  python tools/generate_demo_data.py
Çıktı:     src/main/resources/seed/demo-data.sql

Tohumlu (sabit) rastgelelik kullanır; her çalıştırmada aynı dosyayı üretir. Kitap başlıkları ve yazarlar
gerçektir; ISBN'ler, yayınevleri, baskı yılları, sayfa sayıları, barkodlar, üyeler ve ödünçler uydurmadır.
"""
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from demo_books import BOOKS  # noqa: E402

OUT = Path(__file__).parent.parent / "src/main/resources/seed/demo-data.sql"
rng = random.Random(2026)

SKIP = {
    "Ahmed Arif|Sezai Karakoç", "Yaşar Kemal|Anadolu Efsaneleri", "Cahit Uçuk|Kara Kedi: Çocuk Öyküleri",
    "Muzaffer İzgü|Kırmızı Balık", "Kemalettin Tuğcu|Aşk Doktoru", "Kemalettin Tuğcu|Kırmızı Gül",
    "Ayşe Kulin|Çocuk Kalbi", "Selçuk Altun|Yer Altı Müzesi", "Mustafa Ruhi Şirin|Kuşlar Gelince",
    "Sevim Ak|Tombik Kuş", "Sabahattin Ali|Çocuk Öyküleri", "Christine Nöstlinger|Mini ve Bir Zamanlar",
    "Yasemin Kalender|Hatırlanan Bir Cinayet", "Umberto Eco|Küçük Bir Cinayet", "Émile Zola|Kapan",
    "Agatha Christie|Orient Ekspresi'nin Esrarı", "Arthur Conan Doyle|Kayıp Dünya",
}
CODES = {
    "Rus Edebiyatı": "RUS", "Fransız Edebiyatı": "FRA", "İngiliz Edebiyatı": "ING", "Amerikan Edebiyatı": "AME",
    "Alman Edebiyatı": "ALM", "Türk Edebiyatı": "TUR", "İtalyan ve İspanyol Edebiyatı": "ITI",
    "Latin Amerika Edebiyatı": "LAT", "Bilim Kurgu ve Fantastik": "BKF", "Polisiye ve Gerilim": "POL",
    "Felsefe": "FEL", "Tarih": "TAR", "Bilim ve Doğa": "BIL", "Psikoloji ve Kişisel Gelişim": "PSI",
    "Bilgisayar ve Yazılım": "YAZ", "Çocuk ve Gençlik": "COC", "Şiir ve Tiyatro": "SIR",
}
LITERATURE = {"Rus Edebiyatı", "Fransız Edebiyatı", "İngiliz Edebiyatı", "Amerikan Edebiyatı", "Alman Edebiyatı",
              "Türk Edebiyatı", "İtalyan ve İspanyol Edebiyatı", "Latin Amerika Edebiyatı"}
PUBLISHERS = ["Mavi Kapak Yayınları", "Kızıl Elma Yayınevi", "Kuzey Işığı Kitap", "Çınar Yayıncılık",
              "Mercan Kitaplığı", "Altın Yaprak Yayınları", "Dört Mevsim Kitap", "Yeşil Vadi Yayınları",
              "Gökkuşağı Yayınevi", "Pusula Yayıncılık", "Sedir Yayınları", "Bilge Kitap",
              "Ada Yayınları", "Kervan Kitap"]


def q(text):
    return "'" + text.replace("'", "''") + "'"


def isbn13(serial):
    body = "9780000" + f"{serial:05d}"[-5:]
    total = sum(int(d) * (1 if i % 2 == 0 else 3) for i, d in enumerate(body))
    return body + str((10 - total % 10) % 10)


rows = []  # (isbn, title, author, cats, publisher, year, pages, copies, shelf)
seen = set()
serial = 0
shelf_counter = {}
for category, text in BOOKS.items():
    for line in [x for x in text.strip().split("\n") if x]:
        author, title, orig = line.split("|")
        if f"{author}|{title}" in SKIP or (author, title) in seen:
            continue
        seen.add((author, title))
        orig = int(orig)
        cats = [category]
        if category in LITERATURE and orig <= 1935:
            cats.append("Dünya Klasikleri")
        editions = rng.choices([1, 2, 3], weights=[30, 45, 25])[0]
        pubs = rng.sample(PUBLISHERS, editions)
        for pub in pubs:
            serial += 1
            year = rng.randint(max(1995, orig + 1 if orig > 1995 else 1995), 2025)
            pages = rng.randint(96, 880)
            copies = rng.choices([2, 3, 4, 5, 6], weights=[20, 30, 25, 15, 10])[0]
            n = shelf_counter.get(category, 0) + 1
            shelf_counter[category] = n
            shelf = f"{CODES[category]}-{(n - 1) // 12 + 1:03d}"
            rows.append((isbn13(serial), title, author, cats, pub, year, pages, copies, shelf))

categories = sorted({c for r in rows for c in r[3]})
authors = sorted({r[2] for r in rows})

first = ["Ahmet", "Mehmet", "Mustafa", "Ali", "Hasan", "Emre", "Burak", "Can", "Deniz", "Eren", "Kerem", "Onur",
         "Yusuf", "Berk", "Arda", "Efe", "Kaan", "Mert", "Ömer", "Tolga", "Ayşe", "Fatma", "Zeynep", "Elif",
         "Merve", "Büşra", "Selin", "Defne", "Ece", "İrem", "Naz", "Sude", "Yağmur", "Gizem", "Beyza", "Nur",
         "Aslı", "Ceren", "Dilara", "Esra"]
last = ["Yılmaz", "Kaya", "Demir", "Şahin", "Çelik", "Yıldız", "Yıldırım", "Öztürk", "Aydın", "Özdemir", "Arslan",
        "Doğan", "Kılıç", "Aslan", "Çetin", "Kara", "Koç", "Kurt", "Özkan", "Şimşek", "Polat", "Korkmaz", "Erdoğan",
        "Güneş", "Aksoy", "Avcı", "Tekin", "Bulut", "Acar", "Türk"]
tr = str.maketrans("ÇĞİÖŞÜçğıöşü", "CGIOSUcgiosu")
people = []
used = set()
while len(people) < 64:
    f, l = rng.choice(first), rng.choice(last)
    if (f, l) in used:
        continue
    used.add((f, l))
    people.append((f, l))
members = []
for i, (f, l) in enumerate(people, 1):
    no = f"OGR-2025-{i:03d}"
    email = f"{f}.{l}".translate(tr).lower() + f"{i}@ogrenci.example.com"
    phone = "05" + rng.choice(["32", "33", "35", "41", "42", "50", "52", "53", "54", "55"]) + f"{rng.randint(0, 9999999):07d}"
    mtype = "TEACHER" if i % 16 == 0 else "STUDENT"
    members.append((no, f"{f} {l}", email, phone, mtype, rng.randint(5, 700)))

# Ödünçler: rastgele kopya numaralarından, aynı kopya iki kez aktif olmasın.
barcode_map = []  # (book_index, barcode)
code_no = 0
for bi, r in enumerate(rows):
    for _ in range(r[7]):
        code_no += 1
        barcode_map.append((bi, f"KTP{code_no:06d}"))
pool = list(range(len(barcode_map)))
rng.shuffle(pool)
loans = []
used_books = set()
active_target = 80
idx = 0
member_loads = {}
while len(loans) < active_target and idx < len(pool):
    bi, code = barcode_map[pool[idx]]
    idx += 1
    if bi in used_books:
        continue
    used_books.add(bi)
    m = members[len(loans) % len(members)]
    member_loads[m[0]] = member_loads.get(m[0], 0) + 1
    overdue = len(loans) % 5 == 0
    ago = rng.randint(18, 50) if overdue else rng.randint(1, 12)
    days = 14 if m[4] == "STUDENT" else 30
    loans.append((m[0], code, ago, days, None, rng.choice([0, 0, 0, 1]), "ACTIVE"))
for _ in range(60):
    bi, code = barcode_map[rng.randrange(len(barcode_map))]
    m = rng.choice(members)
    ago = rng.randint(30, 120)
    days = 14 if m[4] == "STUDENT" else 30
    loans.append((m[0], code, ago, days, rng.randint(3, 13), 0, "RETURNED"))

sql = []
sql.append("-- Otomatik üretildi: tools/generate_demo_data.py. Elle düzenlemeyin.")
sql.append("-- Başlıklar/yazarlar gerçektir; ISBN, yayınevi, üye ve ödünç verileri demo amaçlı uydurmadır.")
sql.append("INSERT INTO categories (name) VALUES " + ", ".join(f"({q(c)})" for c in categories) + " ON CONFLICT (name) DO NOTHING;")
sql.append("INSERT INTO publishers (name) VALUES " + ", ".join(f"({q(p)})" for p in PUBLISHERS) + " ON CONFLICT (name) DO NOTHING;")
sql.append("INSERT INTO authors (full_name) SELECT v.n FROM (VALUES " + ", ".join(f"({q(a)})" for a in authors)
           + ") AS v(n) WHERE NOT EXISTS (SELECT 1 FROM authors a WHERE a.full_name = v.n);")
sql.append("CREATE TEMP TABLE seed_books (isbn text, title text, author text, cats text, publisher text, "
           "year int, pages int, copies int, shelf text) ON COMMIT DROP;")
for start in range(0, len(rows), 200):
    chunk = rows[start:start + 200]
    values = ", ".join(
        f"({q(r[0])}, {q(r[1])}, {q(r[2])}, {q('|'.join(r[3]))}, {q(r[4])}, {r[5]}, {r[6]}, {r[7]}, {q(r[8])})"
        for r in chunk)
    sql.append("INSERT INTO seed_books VALUES " + values + ";")
sql.append("INSERT INTO books (isbn, title, publisher_id, publish_year, language, page_count) "
           "SELECT s.isbn, s.title, p.id, s.year, 'Türkçe', s.pages FROM seed_books s "
           "JOIN publishers p ON p.name = s.publisher ON CONFLICT (isbn) DO NOTHING;")
sql.append("INSERT INTO book_authors (book_id, author_id) SELECT b.id, (SELECT min(a.id) FROM authors a WHERE a.full_name = s.author) "
           "FROM seed_books s JOIN books b ON b.isbn = s.isbn ON CONFLICT DO NOTHING;")
sql.append("INSERT INTO book_categories (book_id, category_id) SELECT b.id, c.id FROM seed_books s "
           "JOIN books b ON b.isbn = s.isbn CROSS JOIN LATERAL unnest(string_to_array(s.cats, '|')) AS cn(name) "
           "JOIN categories c ON c.name = cn.name ON CONFLICT DO NOTHING;")
sql.append("INSERT INTO book_copies (book_id, barcode, shelf_location) "
           "SELECT b.id, 'KTP' || lpad((row_number() OVER (ORDER BY s.isbn))::text, 6, '0'), s.shelf "
           "FROM seed_books s JOIN books b ON b.isbn = s.isbn, generate_series(1, s.copies) ON CONFLICT (barcode) DO NOTHING;")
sql.append("INSERT INTO members (member_no, full_name, email, phone, membership_type, registered_at) VALUES "
           + ", ".join(f"({q(m[0])}, {q(m[1])}, {q(m[2])}, {q(m[3])}, {q(m[4])}::membership_enum, CURRENT_DATE - {m[5]})"
                       for m in members) + " ON CONFLICT DO NOTHING;")
vals = ", ".join(f"({q(l[0])}, {q(l[1])}, {l[2]}, {l[3]}, {'NULL' if l[4] is None else l[4]}, {l[5]}, {q(l[6])})" for l in loans)
sql.append("INSERT INTO loans (member_id, copy_id, processed_by, loan_date, due_date, return_date, renew_count, status) "
           "SELECT m.id, c.id, (SELECT min(id) FROM users), CURRENT_DATE - v.ago, CURRENT_DATE - v.ago + v.days, "
           "CASE WHEN v.ret IS NULL THEN NULL ELSE CURRENT_DATE - v.ago + v.ret END, v.renew, v.st::loan_status_enum "
           f"FROM (VALUES {vals}) AS v(member_no, barcode, ago, days, ret, renew, st) "
           "JOIN members m ON m.member_no = v.member_no JOIN book_copies c ON c.barcode = v.barcode "
           "ON CONFLICT DO NOTHING;")
sql.append("UPDATE book_copies SET status = 'LOANED' WHERE id IN (SELECT copy_id FROM loans WHERE return_date IS NULL);")

OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_text("\n".join(sql) + "\n", encoding="utf-8")
print(f"{len(rows)} kitap, {len(barcode_map)} nüsha, {len(members)} üye, {len(loans)} ödünç -> {OUT}")
