# -*- coding: utf-8 -*-
"""'Modern Klasikler' serisi için ek örnek veri üreticisi.

Kullanım:  python tools/generate_modern_classics.py
Çıktı:     src/main/resources/seed/modern-classics.sql

Betik tekrar çalıştırılabilir (idempotent) olacak biçimde yazılır: ISBN ve barkodlar çakışırsa atlanır.
Başlıklar ve yazarlar gerçektir; ISBN, yayınevi, baskı yılı ve sayfa sayıları uydurmadır.
"""
import random
from pathlib import Path

OUT = Path(__file__).parent.parent / "src/main/resources/seed/modern-classics.sql"
rng = random.Random(1984)

CATEGORY = "Modern Klasikler"
BOOKS = """
Milan Kundera|Varolmanın Dayanılmaz Hafifliği|1984
Milan Kundera|Gülüşün ve Unutuşun Kitabı|1979
Milan Kundera|Şaka|1967
Milan Kundera|Kimlik|1998
Milan Kundera|Yavaşlık|1995
Haruki Murakami|Norveç Ormanı|1987
Haruki Murakami|Sahilde Kafka|2002
Haruki Murakami|Yaban Koyunu Kovalamaca|1982
Haruki Murakami|Dans Dans Dans|1988
Haruki Murakami|1Q84|2009
Yasunari Kawabata|Bin Turna Kuşu|1952
Yasunari Kawabata|Kar Memleketi|1948
Yukio Mishima|Altın Tapınak|1956
Yukio Mishima|Maskenin İtirafları|1949
Osamu Dazai|İnsanlığımı Yitirirken|1948
Natsume Sōseki|Kokoro|1914
Natsume Sōseki|Ben Bir Kediyim|1905
Kenzaburō Ōe|Kişisel Bir Mesele|1964
Chinua Achebe|Parçalanıyor Her Şey|1958
Naguib Mahfouz|Midak Sokağı|1947
Naguib Mahfouz|Hırsız ve Köpekler|1961
Naguib Mahfouz|Saray Yolu|1956
J. M. Coetzee|Utanç|1999
J. M. Coetzee|Michael K'nın Yaşamı|1983
J. M. Coetzee|Barbarları Beklerken|1980
Salman Rushdie|Geceyarısı Çocukları|1981
Salman Rushdie|Şeytan Ayetleri|1988
Arundhati Roy|Küçük Şeylerin Tanrısı|1997
Ian McEwan|Kefaret|2001
Ian McEwan|Amsterdam|1998
Ian McEwan|Çimento Bahçesi|1978
Kazuo Ishiguro|Beni Asla Bırakma|2005
Kazuo Ishiguro|Gömülü Dev|2015
Margaret Atwood|Damızlık Kızın Öyküsü|1985
Margaret Atwood|Kedi Gözü|1988
Cormac McCarthy|Yol|2006
Cormac McCarthy|Bu Memleket İhtiyarlara Göre Değil|2005
Don DeLillo|Beyaz Gürültü|1985
Thomas Pynchon|Lot 49'un Çağrısı|1966
Philip Roth|Amerikan Pastoral|1997
Saul Bellow|Herzog|1964
Saul Bellow|Hümboldt'un Armağanı|1975
Alice Munro|Kaçış|2004
Jeanette Winterson|Portakaldan Başka Meyve de Var|1985
Jhumpa Lahiri|Adaş|2003
Max Frisch|Homo Faber|1957
W. G. Sebald|Austerlitz|2001
Elias Canetti|Körleşme|1935
Robert Musil|Niteliksiz Adam|1930
Joseph Roth|Radetzky Marşı|1932
Imre Kertész|Kaderszlik|1975
Ismail Kadare|Ölü Ordunun Generali|1963
Ismail Kadare|Taş Şehirde Günlük|1971
Svetlana Aleksiyeviç|Savaşın Kadın Yüzü Yoktur|1985
Svetlana Aleksiyeviç|Çernobil Duası|1997
Michel Houellebecq|Elementer Parçacıklar|1998
Michel Houellebecq|Harita ve Arazi|2010
Marguerite Duras|Sevgili|1984
Annie Ernaux|Yıllar|2008
Patrick Modiano|Dora Bruder|1997
Romain Gary|Önümüzdeki Hayat|1975
Albert Cossery|Şiddet ve Alay|1964
Elena Ferrante|Yeni Soyadı|2012
Elena Ferrante|Kaybedenin Öyküsü|2014
Natalia Ginzburg|Aile Sözlüğü|1963
Italo Calvino|Kozmokomik Öyküler|1965
Dino Buzzati|Tatar Çölü|1940
Giuseppe Tomasi di Lampedusa|Leopar|1958
Javier Cercas|Salamis Askerleri|2001
Enrique Vila-Matas|Bartleby ve Şürekâsı|2000
Mario Benedetti|Ateşkes|1960
Clarice Lispector|Yıldızın Saati|1977
Clarice Lispector|G. H.'ye Göre Tutku|1964
Juan Gabriel Vásquez|Düşenlerin Sesi|2011
Orhan Pamuk|Sessiz Ev|1983
Orhan Pamuk|Beyaz Kale|1985
Orhan Pamuk|Yeni Hayat|1994
Bilge Karasu|Uzun Sürmüş Bir Günün Akşamı|1970
Vüs'at O. Bener|Buzul Çağı Notları|1982
Leyla Erbil|Tuhaf Bir Kadın|1971
Yusuf Atılgan|Anayurt Oteli|1973
Yusuf Atılgan|Aylak Adam|1959
Ferit Edgü|O: Hakkâri'de Bir Mevsim|1977
Tezer Özlü|Çocukluğun Soğuk Geceleri|1980
Sevgi Soysal|Tante Rosa|1968
Sevgi Soysal|Yürümek|1970
Nedim Gürsel|Boğazkesen|1995
Murathan Mungan|Üç Aynalı Kırk Oda|1994
Bejan Matur|Dağın Ardındaki Mavi|2006
Hakan Günday|Azil|2007
Ahmet Altan|Kılıç Yarası Gibi|1998
Zülfü Livaneli|Mutluluk|2002
Yaşar Kemal|Binboğalar Efsanesi|1971
""".strip().split("\n")

PUBLISHERS = ["Mavi Kapak Yayınları", "Kızıl Elma Yayınevi", "Kuzey Işığı Kitap", "Çınar Yayıncılık",
              "Mercan Kitaplığı", "Altın Yaprak Yayınları", "Dört Mevsim Kitap", "Yeşil Vadi Yayınları",
              "Gökkuşağı Yayınevi", "Pusula Yayıncılık", "Sedir Yayınları", "Bilge Kitap", "Ada Yayınları",
              "Kervan Kitap"]


def q(text):
    return "'" + text.replace("'", "''") + "'"


def isbn13(serial):
    body = "9780001" + f"{serial:05d}"
    total = sum(int(d) * (1 if i % 2 == 0 else 3) for i, d in enumerate(body))
    return body + str((10 - total % 10) % 10)


rows = []
serial = 0
for line in BOOKS:
    author, title, orig = line.split("|")
    for pub in rng.sample(PUBLISHERS, rng.choices([1, 2, 3], weights=[25, 45, 30])[0]):
        serial += 1
        rows.append((isbn13(serial), title, author, pub, rng.randint(max(1996, int(orig) + 1), 2025),
                     rng.randint(120, 720), rng.choices([2, 3, 4, 5], weights=[25, 35, 25, 15])[0],
                     f"MKL-{(serial - 1) // 12 + 1:03d}"))

authors = sorted({r[2] for r in rows})
sql = ["-- Otomatik üretildi: tools/generate_modern_classics.py. Elle düzenlemeyin.",
       "-- Başlıklar/yazarlar gerçektir; ISBN, yayınevi, baskı yılı ve sayfa sayıları demo amaçlı uydurmadır.",
       f"INSERT INTO categories (name) VALUES ({q(CATEGORY)}) ON CONFLICT (name) DO NOTHING;",
       "INSERT INTO publishers (name) VALUES " + ", ".join(f"({q(p)})" for p in PUBLISHERS) + " ON CONFLICT (name) DO NOTHING;",
       "INSERT INTO authors (full_name) SELECT v.n FROM (VALUES " + ", ".join(f"({q(a)})" for a in authors)
       + ") AS v(n) WHERE NOT EXISTS (SELECT 1 FROM authors a WHERE a.full_name = v.n);",
       "CREATE TEMP TABLE seed_mk (isbn text, title text, author text, publisher text, year int, pages int, "
       "copies int, shelf text) ON COMMIT DROP;"]
for i in range(0, len(rows), 150):
    sql.append("INSERT INTO seed_mk VALUES " + ", ".join(
        f"({q(r[0])}, {q(r[1])}, {q(r[2])}, {q(r[3])}, {r[4]}, {r[5]}, {r[6]}, {q(r[7])})" for r in rows[i:i + 150]) + ";")
sql += [
    "INSERT INTO books (isbn, title, publisher_id, publish_year, language, page_count) "
    "SELECT s.isbn, s.title, p.id, s.year, 'Türkçe', s.pages FROM seed_mk s JOIN publishers p ON p.name = s.publisher "
    "ON CONFLICT (isbn) DO NOTHING;",
    "INSERT INTO book_authors (book_id, author_id) SELECT b.id, (SELECT min(a.id) FROM authors a WHERE a.full_name = s.author) "
    "FROM seed_mk s JOIN books b ON b.isbn = s.isbn ON CONFLICT DO NOTHING;",
    f"INSERT INTO book_categories (book_id, category_id) SELECT b.id, c.id FROM seed_mk s JOIN books b ON b.isbn = s.isbn "
    f"JOIN categories c ON c.name = {q(CATEGORY)} ON CONFLICT DO NOTHING;",
    "INSERT INTO book_copies (book_id, barcode, shelf_location) "
    "SELECT b.id, 'MKL' || lpad((row_number() OVER (ORDER BY s.isbn))::text, 6, '0'), s.shelf "
    "FROM seed_mk s JOIN books b ON b.isbn = s.isbn, generate_series(1, s.copies) ON CONFLICT (barcode) DO NOTHING;",
]
OUT.write_text("\n".join(sql) + "\n", encoding="utf-8")
print(f"{len(BOOKS)} başlık, {len(rows)} baskı, {sum(r[6] for r in rows)} nüsha -> {OUT}")
