# -*- coding: utf-8 -*-
"""Demo katalog verisi: kategori -> "Yazar|Başlık|Özgün yayın yılı" satırları (Türkçe başlıklarla)."""

BOOKS = {
"Rus Edebiyatı": """
Fyodor Dostoyevski|Suç ve Ceza|1866
Fyodor Dostoyevski|Budala|1869
Fyodor Dostoyevski|Karamazov Kardeşler|1880
Fyodor Dostoyevski|Ezilenler|1861
Fyodor Dostoyevski|Yeraltından Notlar|1864
Fyodor Dostoyevski|Ecinniler|1872
Fyodor Dostoyevski|Beyaz Geceler|1848
Fyodor Dostoyevski|Genç Adam|1875
Lev Tolstoy|Savaş ve Barış|1869
Lev Tolstoy|Anna Karenina|1877
Lev Tolstoy|Diriliş|1899
Lev Tolstoy|İvan İlyiç'in Ölümü|1886
Lev Tolstoy|Kreutzer Sonat|1889
Lev Tolstoy|Hacı Murat|1912
Anton Çehov|Vişne Bahçesi|1904
Anton Çehov|Martı|1896
Anton Çehov|Üç Kız Kardeş|1901
Anton Çehov|Kuğu Şarkısı|1887
Nikolay Gogol|Ölü Canlar|1842
Nikolay Gogol|Palto|1842
Nikolay Gogol|Müfettiş|1836
Aleksandr Puşkin|Yevgeni Onegin|1833
Aleksandr Puşkin|Kapitan'ın Kızı|1836
Aleksandr Puşkin|Maça Kızı|1834
Ivan Turgenyev|Babalar ve Oğullar|1862
Ivan Turgenyev|Asil Yuvası|1859
Ivan Turgenyev|Bir Avcının Notları|1852
Ivan Gonçarov|Oblomov|1859
Mihail Lermontov|Zamanımızın Bir Kahramanı|1840
Mihail Bulgakov|Usta ile Margarita|1967
Mihail Bulgakov|Köpek Kalbi|1925
Mihail Bulgakov|Ölümcül Yumurtalar|1925
Maksim Gorki|Ana|1906
Maksim Gorki|Çocukluğum|1913
Maksim Gorki|Alt Katta|1902
Boris Pasternak|Doktor Jivago|1957
Aleksandr Soljenitsin|İvan Denisoviç'in Bir Günü|1962
Aleksandr Soljenitsin|Kanser Koğuşu|1968
Vladimir Nabokov|Lolita|1955
Vladimir Nabokov|Maşenka|1926
Mihail Şolohov|Ve Durgun Akardı Don|1940
Yevgeni Zamyatin|Biz|1924
Nikolay Çernişevski|Ne Yapmalı?|1863
Lev Tolstoy|Çocukluk|1852
Anton Çehov|Kaştanka|1887
""",
"Fransız Edebiyatı": """
Victor Hugo|Sefiller|1862
Victor Hugo|Notre Dame'ın Kamburu|1831
Victor Hugo|Deniz İşçileri|1866
Victor Hugo|Bir İdam Mahkûmunun Son Günü|1829
Victor Hugo|Doksan Üç|1874
Alexandre Dumas|Monte Kristo Kontu|1844
Alexandre Dumas|Üç Silahşörler|1844
Alexandre Dumas|Demir Maskeli Adam|1850
Alexandre Dumas|Kara Lale|1850
Honoré de Balzac|Goriot Baba|1835
Honoré de Balzac|Kayıp Hayaller|1843
Honoré de Balzac|Vadideki Zambak|1835
Honoré de Balzac|Eugénie Grandet|1833
Gustave Flaubert|Madame Bovary|1857
Gustave Flaubert|Duygusal Eğitim|1869
Gustave Flaubert|Salammbô|1862
Stendhal|Kırmızı ve Siyah|1830
Stendhal|Parma Manastırı|1839
Émile Zola|Germinal|1885
Émile Zola|Nana|1880
Émile Zola|Kapan|1877
Émile Zola|Meyhane|1877
Guy de Maupassant|Bir Hayat|1883
Guy de Maupassant|Düşkün Kız|1880
Guy de Maupassant|Güzel Dost|1885
Marcel Proust|Swann'ların Tarafı|1913
Marcel Proust|Kayıp Zamanın İzinde: Çiçek Açmış Genç Kızların Gölgesinde|1919
Albert Camus|Yabancı|1942
Albert Camus|Veba|1947
Albert Camus|Düşüş|1956
Albert Camus|Sisifos Söyleni|1942
Jean-Paul Sartre|Bulantı|1938
Jean-Paul Sartre|Duvar|1939
Jean-Paul Sartre|Kapalı Oturum|1944
Antoine de Saint-Exupéry|Küçük Prens|1943
Antoine de Saint-Exupéry|Gece Uçuşu|1931
Jules Verne|Dünyanın Merkezine Yolculuk|1864
Jules Verne|Seksen Günde Devrialem|1872
Jules Verne|Denizler Altında Yirmi Bin Fersah|1870
Jules Verne|Gizemli Ada|1875
Voltaire|Candide|1759
Voltaire|Zadig|1747
Molière|Cimri|1668
Molière|Tartuffe|1664
Charles Baudelaire|Kötülük Çiçekleri|1857
Albert Camus|Mutlu Ölüm|1971
Simone de Beauvoir|İkinci Cins|1949
André Gide|Dar Kapı|1909
Romain Rolland|Jean-Christophe|1912
Choderlos de Laclos|Tehlikeli İlişkiler|1782
""",
"İngiliz Edebiyatı": """
Charles Dickens|Büyük Umutlar|1861
Charles Dickens|Oliver Twist|1838
Charles Dickens|David Copperfield|1850
Charles Dickens|İki Şehrin Hikâyesi|1859
Charles Dickens|Noel Şarkısı|1843
Jane Austen|Gurur ve Önyargı|1813
Jane Austen|Emma|1815
Jane Austen|Akıl ve Duygu|1811
Jane Austen|İkna|1817
Charlotte Brontë|Jane Eyre|1847
Emily Brontë|Uğultulu Tepeler|1847
Anne Brontë|Wildfell Hall'ın Kiracısı|1848
Thomas Hardy|Tess|1891
Thomas Hardy|Çılgın Kalabalıktan Uzak|1874
George Orwell|1984|1949
George Orwell|Hayvan Çiftliği|1945
George Orwell|Katalonya'ya Selam|1938
Aldous Huxley|Cesur Yeni Dünya|1932
William Shakespeare|Hamlet|1603
William Shakespeare|Macbeth|1606
William Shakespeare|Othello|1604
William Shakespeare|Romeo ve Juliet|1597
William Shakespeare|Kral Lear|1606
William Shakespeare|Yaz Gecesi Rüyası|1600
William Shakespeare|Venedik Taciri|1600
Daniel Defoe|Robinson Crusoe|1719
Jonathan Swift|Güliver'in Gezileri|1726
Mary Shelley|Frankenstein|1818
Bram Stoker|Drakula|1897
Oscar Wilde|Dorian Gray'in Portresi|1890
Robert Louis Stevenson|Define Adası|1883
Robert Louis Stevenson|Dr. Jekyll ve Mr. Hyde|1886
Virginia Woolf|Mrs. Dalloway|1925
Virginia Woolf|Dalgalar|1931
Virginia Woolf|Kendine Ait Bir Oda|1929
Joseph Conrad|Karanlığın Yüreği|1899
Lewis Carroll|Alice Harikalar Diyarında|1865
William Golding|Sineklerin Tanrısı|1954
Kazuo Ishiguro|Günden Kalanlar|1989
Doris Lessing|Altın Defter|1962
J. R. R. Tolkien|Yüzüklerin Efendisi: Yüzük Kardeşliği|1954
J. R. R. Tolkien|Hobbit|1937
Arthur Conan Doyle|Sherlock Holmes'un Maceraları|1892
George Eliot|Middlemarch|1871
William Makepeace Thackeray|Gurur Panayırı|1848
""",
"Amerikan Edebiyatı": """
Ernest Hemingway|Yaşlı Adam ve Deniz|1952
Ernest Hemingway|Çanlar Kimin İçin Çalıyor|1940
Ernest Hemingway|Silahlara Veda|1929
Ernest Hemingway|Güneş de Doğar|1926
F. Scott Fitzgerald|Muhteşem Gatsby|1925
F. Scott Fitzgerald|Gece Bu Kadar Tatlıyken|1934
John Steinbeck|Gazap Üzümleri|1939
John Steinbeck|Fareler ve İnsanlar|1937
John Steinbeck|Cennetin Doğusu|1952
John Steinbeck|Bitmeyen Kış|1961
Mark Twain|Tom Sawyer'in Maceraları|1876
Mark Twain|Huckleberry Finn'in Maceraları|1884
Mark Twain|Prens ile Dilenci|1881
Herman Melville|Moby Dick|1851
Herman Melville|Bartleby|1853
Harper Lee|Bülbülü Öldürmek|1960
J. D. Salinger|Çavdar Tarlasında Çocuklar|1951
Jack London|Beyaz Diş|1906
Jack London|Vahşetin Çağrısı|1903
Jack London|Martin Eden|1909
Jack London|Demir Ökçe|1908
Edgar Allan Poe|Kuyu ve Sarkaç|1842
Edgar Allan Poe|Kara Kedi ve Diğer Öyküler|1843
Nathaniel Hawthorne|Kızıl Damga|1850
William Faulkner|Ses ve Öfke|1929
William Faulkner|Döşeğimde Ölürken|1930
Toni Morrison|Sevilen|1987
Toni Morrison|Mavi Gözlü|1970
Harriet Beecher Stowe|Tom Amca'nın Kulübesi|1852
Louisa May Alcott|Küçük Kadınlar|1868
Ray Bradbury|Fahrenheit 451|1953
Kurt Vonnegut|Mezbaha Beş|1969
Joseph Heller|Karargâh-22|1961
Truman Capote|Soğukkanlılıkla|1966
Henry Miller|Oğlak Dönencesi|1939
Jack Kerouac|Yolda|1957
Ken Kesey|Guguk Kuşu|1962
Philip Roth|Portnoy'un Şikâyeti|1969
Paul Auster|New York Üçlemesi|1987
Arthur Miller|Cadı Avı|1953
Tennessee Williams|Arzu Tramvayı|1947
Stephen King|Parlayış|1977
""",
"Alman Edebiyatı": """
Johann Wolfgang von Goethe|Faust|1808
Johann Wolfgang von Goethe|Genç Werther'in Acıları|1774
Friedrich Schiller|Haydutlar|1781
Friedrich Schiller|Wilhelm Tell|1804
Thomas Mann|Büyülü Dağ|1924
Thomas Mann|Buddenbrook Ailesi|1901
Thomas Mann|Venedik'te Ölüm|1912
Hermann Hesse|Bozkırkurdu|1927
Hermann Hesse|Siddhartha|1922
Hermann Hesse|Narcissus ile Goldmund|1930
Hermann Hesse|Camdan Boncuk Oyunu|1943
Hermann Hesse|Demian|1919
Franz Kafka|Dava|1925
Franz Kafka|Şato|1926
Franz Kafka|Dönüşüm|1915
Franz Kafka|Amerika|1927
Erich Maria Remarque|Batı Cephesinde Yeni Bir Şey Yok|1929
Erich Maria Remarque|Üç Arkadaş|1936
Erich Maria Remarque|Zafer Takı|1945
Günter Grass|Teneke Trampet|1959
Heinrich Böll|Katharina Blum'un Çiğnenen Onuru|1974
Bertolt Brecht|Cesaret Ana ve Çocukları|1941
Bertolt Brecht|Galilei'nin Yaşamı|1943
Patrick Süskind|Koku|1985
Michael Ende|Momo|1973
Michael Ende|Bitmeyen Öykü|1979
Rainer Maria Rilke|Genç Bir Şaire Mektuplar|1929
Friedrich Dürrenmatt|Hakim ve Celladı|1950
Stefan Zweig|Satranç|1942
Stefan Zweig|Bilinmeyen Bir Kadının Mektubu|1922
Stefan Zweig|Yanmış Bir Yürek|1938
Bernhard Schlink|Okuyucu|1995
Christa Wolf|Medea|1996
Theodor Fontane|Effi Briest|1895
E. T. A. Hoffmann|Kum Adam|1816
""",
"Türk Edebiyatı": """
Orhan Pamuk|Kar|2002
Orhan Pamuk|Benim Adım Kırmızı|1998
Orhan Pamuk|Masumiyet Müzesi|2008
Orhan Pamuk|Kara Kitap|1990
Orhan Pamuk|İstanbul: Hatıralar ve Şehir|2003
Yaşar Kemal|İnce Memed|1955
Yaşar Kemal|Yılanı Öldürseler|1976
Yaşar Kemal|Orta Direk|1960
Yaşar Kemal|Ölmez Otu|1968
Sabahattin Ali|Kürk Mantolu Madonna|1943
Sabahattin Ali|İçimizdeki Şeytan|1940
Sabahattin Ali|Kuyucaklı Yusuf|1937
Ahmet Hamdi Tanpınar|Huzur|1949
Ahmet Hamdi Tanpınar|Saatleri Ayarlama Enstitüsü|1962
Ahmet Hamdi Tanpınar|Mahur Beste|1975
Oğuz Atay|Tutunamayanlar|1971
Oğuz Atay|Tehlikeli Oyunlar|1973
Oğuz Atay|Bir Bilim Adamının Romanı|1975
Peyami Safa|Dokuzuncu Hariciye Koğuşu|1930
Peyami Safa|Fatih-Harbiye|1931
Reşat Nuri Güntekin|Çalıkuşu|1922
Reşat Nuri Güntekin|Yaprak Dökümü|1930
Halide Edib Adıvar|Sinekli Bakkal|1936
Halide Edib Adıvar|Ateşten Gömlek|1922
Yakup Kadri Karaosmanoğlu|Yaban|1932
Yakup Kadri Karaosmanoğlu|Kiralık Konak|1922
Refik Halit Karay|Memleket Hikâyeleri|1919
Aziz Nesin|Zübük|1961
Aziz Nesin|Böyle Gelmiş Böyle Gitmez|1957
Sait Faik Abasıyanık|Sarnıç|1939
Sait Faik Abasıyanık|Semaver|1936
Orhan Kemal|Bereketli Topraklar Üzerinde|1954
Orhan Kemal|Murtaza|1952
Kemal Tahir|Devlet Ana|1967
Kemal Tahir|Yorgun Savaşçı|1965
Nazım Hikmet|Memleketimden İnsan Manzaraları|1966
Nazım Hikmet|Kuvayi Milliye Destanı|1968
Elif Şafak|Aşk|2009
Elif Şafak|Baba ve Piç|2006
Elif Şafak|İskender|2011
Latife Tekin|Sevgili Arsız Ölüm|1983
Adalet Ağaoğlu|Ölmeye Yatmak|1973
Ece Ayhan|Yort Savul|1977
Tarık Buğra|Küçük Ağa|1963
Mehmet Rauf|Eylül|1901
Ahmet Mithat Efendi|Felatun Bey ile Rakım Efendi|1875
Namık Kemal|İntibah|1876
Mustafa Kutlu|Yoksulluk İçimizde|1980
Hasan Ali Toptaş|Gölgesizler|1995
Bilge Karasu|Gece|1985
""",
"İtalyan ve İspanyol Edebiyatı": """
Dante Alighieri|İlahi Komedya|1320
Giovanni Boccaccio|Decameron|1353
Umberto Eco|Gülün Adı|1980
Umberto Eco|Foucault Sarkacı|1988
Umberto Eco|Baudolino|2000
Italo Calvino|Görünmez Kentler|1972
Italo Calvino|Ağaçlardaki Baron|1957
Italo Calvino|İkiye Bölünmüş Vikont|1952
Italo Calvino|Bir Kış Gecesi Eğer Bir Yolcu|1979
Elena Ferrante|Muhteşem Arkadaşım|2011
Luigi Pirandello|Sahnede Altı Kişi|1921
Luigi Pirandello|Merhum Mattia Pascal|1904
Alessandro Manzoni|Nişanlılar|1827
Carlo Collodi|Pinokyo|1883
Niccolò Machiavelli|Prens|1532
Primo Levi|Bunlar da mı İnsan?|1947
Alberto Moravia|Kayıtsızlar|1929
Cesare Pavese|Ay ve Şenlik Ateşleri|1950
Miguel de Cervantes|Don Kişot|1605
Federico García Lorca|Kanlı Düğün|1933
Federico García Lorca|Bernarda Alba'nın Evi|1936
Carlos Ruiz Zafón|Rüzgârın Gölgesi|2001
Carlos Ruiz Zafón|Melek Oyunu|2008
Arturo Pérez-Reverte|Dumas Kulübü|1993
Javier Marías|Yarın Yüzünde Savaş|1994
José Saramago|Körlük|1995
José Saramago|Bütün İsimler|1997
José Saramago|Filin Yolculuğu|2008
Fernando Pessoa|Huzursuzluğun Kitabı|1982
Camilo José Cela|Pascual Duarte'nin Ailesi|1942
Miguel de Unamuno|Sis|1914
Lope de Vega|Fuente Ovejuna|1619
Eça de Queirós|Kuzen Basílio|1878
Ignazio Silone|Fontamara|1933
""",
"Latin Amerika Edebiyatı": """
Gabriel García Márquez|Yüzyıllık Yalnızlık|1967
Gabriel García Márquez|Kolera Günlerinde Aşk|1985
Gabriel García Márquez|Önceden Bildirilen Bir Ölümün Kroniği|1981
Gabriel García Márquez|Albay'a Mektup Yok|1961
Gabriel García Márquez|Anlatmak İçin Yaşamak|2002
Gabriel García Márquez|Patriğin Sonbaharı|1975
Jorge Luis Borges|Alef|1949
Jorge Luis Borges|Kurgular|1944
Jorge Luis Borges|Kum Kitabı|1975
Julio Cortázar|Seksek|1963
Julio Cortázar|Okuyucu Kumpası Oyunu|1960
Isabel Allende|Ruhlar Evi|1982
Isabel Allende|Eva Luna|1987
Isabel Allende|Talih Kızı|1999
Mario Vargas Llosa|Kent ve Köpekler|1963
Mario Vargas Llosa|Keçinin Şöleni|2000
Mario Vargas Llosa|Yeşil Ev|1966
Pablo Neruda|Yirmi Aşk Şiiri ve Bir Umutsuz Şarkı|1924
Pablo Neruda|Kaptan'ın Dizeleri|1952
Pablo Neruda|Yaşadığımı İtiraf Ediyorum|1974
Paulo Coelho|Simyacı|1988
Paulo Coelho|Veronika Ölmek İstiyor|1998
Paulo Coelho|Onbirinci Dakika|2003
Octavio Paz|Yalnızlık Labirenti|1950
Juan Rulfo|Pedro Páramo|1955
Carlos Fuentes|Artemio Cruz'un Ölümü|1962
Roberto Bolaño|Vahşi Dedektifler|1998
Roberto Bolaño|2666|2004
Ernesto Sabato|Tünel|1948
Laura Esquivel|Kakaolu Sıcak Çikolata|1989
Eduardo Galeano|Latin Amerika'nın Kesik Damarları|1971
Machado de Assis|Brás Cubas'ın Ölümünden Sonra Anıları|1881
Jorge Amado|Gabriela, Karanfil ve Tarçın|1958
""",
"Bilim Kurgu ve Fantastik": """
Isaac Asimov|Vakıf|1951
Isaac Asimov|Vakıf ve İmparatorluk|1952
Isaac Asimov|Ben, Robot|1950
Isaac Asimov|Çelik Mağaralar|1954
Isaac Asimov|Çıplak Güneş|1957
Frank Herbert|Dune: Çöl Gezegeni|1965
Frank Herbert|Dune Mesihi|1969
Arthur C. Clarke|2001: Bir Uzay Destanı|1968
Arthur C. Clarke|Childhood's End: Çocukluğun Sonu|1953
Philip K. Dick|Androidler Elektrikli Koyun Düşler mi?|1968
Philip K. Dick|Ubik|1969
Philip K. Dick|Yüksek Şatodaki Adam|1962
Ursula K. Le Guin|Mülksüzler|1974
Ursula K. Le Guin|Karanlığın Sol Eli|1969
Ursula K. Le Guin|Yerdeniz Büyücüsü|1968
H. G. Wells|Zaman Makinesi|1895
H. G. Wells|Dünyalar Savaşı|1898
H. G. Wells|Görünmez Adam|1897
H. G. Wells|Doktor Moreau'nun Adası|1896
Stanisław Lem|Solaris|1961
Stanisław Lem|Cyberiad|1965
Douglas Adams|Galaksinin Otostopçu Rehberi|1979
Orson Scott Card|Ender'in Oyunu|1985
William Gibson|Neuromancer|1984
Liu Cixin|Üç Cisim Problemi|2008
Liu Cixin|Karanlık Orman|2008
Neal Stephenson|Snow Crash|1992
Robert A. Heinlein|Yabancı Bir Diyarda Yabancı|1961
Aldous Huxley|Ada|1962
George R. R. Martin|Taht Oyunları|1996
George R. R. Martin|Kralların Çarpışması|1998
Terry Pratchett|Renklerin Büyüsü|1983
Terry Pratchett|Mort|1987
C. S. Lewis|Aslan, Cadı ve Dolap|1950
C. S. Lewis|Prens Kaspiyan|1951
Andrzej Sapkowski|Son Dilek|1993
Patrick Rothfuss|Rüzgârın Adı|2007
Suzanne Collins|Açlık Oyunları|2008
Mary Shelley|Son İnsan|1826
Ray Bradbury|Marsıl Kronikleri|1950
""",
"Polisiye ve Gerilim": """
Agatha Christie|Doğu Ekspresinde Cinayet|1934
Agatha Christie|Nil'de Ölüm|1937
Agatha Christie|On Küçük Zenci|1939
Agatha Christie|Roger Ackroyd Cinayeti|1926
Agatha Christie|Orient Ekspresi'nin Esrarı|1934
Agatha Christie|Aynalı Ölüm|1952
Agatha Christie|Üçüncü Kız|1966
Arthur Conan Doyle|Baskerville'lerin Köpeği|1902
Arthur Conan Doyle|Kızıl Dosya|1887
Arthur Conan Doyle|Dörtlerin İşareti|1890
Dan Brown|Da Vinci Şifresi|2003
Dan Brown|Melekler ve Şeytanlar|2000
Dan Brown|Kayıp Sembol|2009
Dan Brown|Cehennem|2013
Stieg Larsson|Ejderha Dövmeli Kız|2005
Stieg Larsson|Ateşle Oynayan Kız|2006
Raymond Chandler|Büyük Uyku|1939
Dashiell Hammett|Malta Şahini|1930
Georges Simenon|Maigret Tuzak Kuruyor|1955
Patricia Highsmith|Yetenekli Bay Ripley|1955
Gillian Flynn|Kayıp Kız|2012
Paula Hawkins|Trendeki Kız|2015
Jo Nesbø|Kardan Adam|2007
Henning Mankell|Katiller Cumhuriyeti|1991
Ahmet Ümit|Beyoğlu Rapsodisi|2003
Ahmet Ümit|Sultanı Öldürmek|2012
Ahmet Ümit|Kırmızı Zamanlı Cinayet Şirketi|2011
Ahmet Ümit|Patasana|2000
Ahmet Ümit|İstanbul Hatırası|2010
Ahmet Ümit|Bab-ı Esrar|2013
Yasemin Kalender|Hatırlanan Bir Cinayet|2016
Umberto Eco|Küçük Bir Cinayet|1983
Arthur Conan Doyle|Kayıp Dünya|1912
Maurice Leblanc|Arsène Lupin: Centilmen Hırsız|1907
Edgar Wallace|Dört Adil Adam|1905
John le Carré|Soğuktan Gelen Casus|1963
Thomas Harris|Kuzuların Sessizliği|1988
""",
"Felsefe": """
Platon|Devlet|-375
Platon|Şölen|-385
Platon|Sokrates'in Savunması|-399
Aristoteles|Nikomakhos'a Etik|-340
Aristoteles|Politika|-350
René Descartes|Metot Üzerine Konuşma|1637
René Descartes|Metafizik Düşünceler|1641
Baruch Spinoza|Etika|1677
Immanuel Kant|Saf Aklın Eleştirisi|1781
Immanuel Kant|Pratik Aklın Eleştirisi|1788
Immanuel Kant|Ahlak Metafiziğinin Temellendirilmesi|1785
Friedrich Nietzsche|Böyle Buyurdu Zerdüşt|1883
Friedrich Nietzsche|İyinin ve Kötünün Ötesinde|1886
Friedrich Nietzsche|Ecce Homo|1908
Friedrich Nietzsche|Putların Alacakaranlığı|1889
Friedrich Nietzsche|Ahlakın Soykütüğü Üzerine|1887
Arthur Schopenhauer|İstenç ve Tasarım Olarak Dünya|1818
Søren Kierkegaard|Korku ve Titreme|1843
Georg W. F. Hegel|Tinin Fenomenolojisi|1807
Karl Marx|Kapital|1867
Karl Marx|Komünist Manifesto|1848
John Locke|İnsan Anlığı Üzerine Bir Deneme|1689
David Hume|İnsan Doğası Üzerine İnceleme|1739
Jean-Jacques Rousseau|Toplum Sözleşmesi|1762
Jean-Jacques Rousseau|İtiraflar|1782
Thomas Hobbes|Leviathan|1651
Ludwig Wittgenstein|Tractatus|1921
Martin Heidegger|Varlık ve Zaman|1927
Hannah Arendt|İnsanlık Durumu|1958
Hannah Arendt|Totalitarizmin Kaynakları|1951
Michel Foucault|Deliliğin Tarihi|1961
Michel Foucault|Hapishanenin Doğuşu|1975
Bertrand Russell|Felsefenin Sorunları|1912
Bertrand Russell|Mutluluk Yolu|1930
Albert Camus|İsyankâr İnsan|1951
Marcus Aurelius|Kendime Düşünceler|180
Seneca|Ahlaki Mektuplar|65
Epiktetos|El Kitabı|125
Karl Popper|Açık Toplum ve Düşmanları|1945
Thomas Kuhn|Bilimsel Devrimlerin Yapısı|1962
Ibn Rüşd|Faslü'l-Makal|1180
Farabi|Erdemli Şehir|950
Ibn Haldun|Mukaddime|1377
Montaigne|Denemeler|1580
Francis Bacon|Yeni Organon|1620
""",
"Tarih": """
Yuval Noah Harari|Sapiens|2011
Yuval Noah Harari|Homo Deus|2015
Yuval Noah Harari|21. Yüzyıl İçin 21 Ders|2018
Halil İnalcık|Osmanlı İmparatorluğu: Klasik Çağ|1973
Halil İnalcık|Osmanlı'da Devlet, Hukuk ve Adalet|2000
Mustafa Kemal Atatürk|Nutuk|1927
Bernard Lewis|Modern Türkiye'nin Doğuşu|1961
Eric Hobsbawm|Aşırılıklar Çağı|1994
Eric Hobsbawm|Devrim Çağı|1962
Eric Hobsbawm|Sermaye Çağı|1975
Eric Hobsbawm|İmparatorluk Çağı|1987
Fernand Braudel|Akdeniz ve Akdeniz Dünyası|1949
Herodot|Tarih|-430
Thukydides|Peloponnesos Savaşı Tarihi|-411
Ibn Battuta|Seyahatname|1355
Evliya Çelebi|Seyahatname|1680
Orhan Şaik Gökyay|Dedem Korkut Kitabı|1973
Jared Diamond|Tüfek, Mikrop ve Çelik|1997
Jared Diamond|Çöküş|2005
Niall Ferguson|Medeniyet|2011
William Dalrymple|Anarşi|2019
Paul Kennedy|Büyük Güçlerin Yükseliş ve Çöküşleri|1987
Norman Davies|Avrupa Tarihi|1996
Stephen Kinzer|Şahın Bütün Adamları|2003
Orlando Figes|Rus Devrimi: Halkın Trajedisi|1996
Timothy Snyder|Kanlı Topraklar|2010
Ilber Ortaylı|İmparatorluğun En Uzun Yüzyılı|1983
Ilber Ortaylı|Türkiye'nin Yakın Tarihi|2007
Ilber Ortaylı|Osmanlı'yı Yeniden Keşfetmek|2006
Cemal Kafadar|İki Cihan Âresinde|1995
Yılmaz Öztuna|Devletler ve Hanedanlar|1996
Ahmed Cevdet Paşa|Kısas-ı Enbiya ve Tevarih-i Hulefa|1858
Barbara Tuchman|Ağustos Topları|1962
Anthony Beevor|Stalingrad|1998
Ian Kershaw|Hitler|1998
Will Durant|Medeniyet Tarihi|1935
Edward Gibbon|Roma İmparatorluğu'nun Gerileyiş ve Çöküş Tarihi|1776
Yaşar Kemal|Anadolu Efsaneleri|1970
""",
"Bilim ve Doğa": """
Stephen Hawking|Zamanın Kısa Tarihi|1988
Stephen Hawking|Evrenin Kısa Tarihi|2005
Stephen Hawking|Büyük Tasarım|2010
Carl Sagan|Kozmos|1980
Carl Sagan|Pale Blue Dot|1994
Carl Sagan|Karanlık Bir Dünyada Bilimin Mum Işığı|1995
Richard Dawkins|Bencil Gen|1976
Richard Dawkins|Tanrı Yanılgısı|2006
Charles Darwin|Türlerin Kökeni|1859
Charles Darwin|İnsanın Türeyişi|1871
Richard Feynman|Elbette Nasıl Eğleniyorsunuz Bay Feynman|1985
Richard Feynman|Fizik Dersleri|1964
Albert Einstein|Görelilik Teorisi|1916
Albert Einstein|Fizik ve Gerçeklik|1936
Isaac Newton|Doğa Felsefesinin Matematik İlkeleri|1687
Galileo Galilei|İki Büyük Dünya Sistemi Hakkında Diyalog|1632
Nikola Tesla|Benim Hayatım|1919
Marie Curie|Radyoaktivite|1935
Rachel Carson|Sessiz Bahar|1962
Neil deGrasse Tyson|Astrofizik|2017
Bill Bryson|Neredeyse Her Şeyin Kısa Tarihi|2003
Brian Greene|Zarif Evren|1999
Brian Greene|Kozmosun Dokusu|2004
Michio Kaku|Hiperuzay|1994
Michio Kaku|Geleceğin Fiziği|2011
Sean Carroll|Evrenin Büyük Resmi|2016
Roger Penrose|Kralın Yeni Usu|1989
Lisa Randall|Çarpık Geçitler|2005
Erwin Schrödinger|Yaşam Nedir?|1944
Werner Heisenberg|Fizik ve Felsefe|1958
Paul Davies|Son Üç Dakika|1994
Siddhartha Mukherjee|Tüm Hastalıkların Kralı|2010
Oliver Sacks|Karısını Şapka Sanan Adam|1985
Lewis Thomas|Bir Hücrenin Yaşamı|1974
Edward O. Wilson|Doğanın Dokusu|1998
Jane Goodall|Gombe'nin Şempanzeleri|1986
Alexander von Humboldt|Kosmos|1845
Ahmed Arif|Sezai Karakoç|1968
""",
"Psikoloji ve Kişisel Gelişim": """
Sigmund Freud|Rüyaların Yorumu|1899
Sigmund Freud|Psikanalize Giriş|1916
Sigmund Freud|Totem ve Tabu|1913
Carl Gustav Jung|Anılar, Düşler, Düşünceler|1962
Carl Gustav Jung|İnsan ve Sembolleri|1964
Viktor Frankl|İnsanın Anlam Arayışı|1946
Daniel Kahneman|Hızlı ve Yavaş Düşünme|2011
Erich Fromm|Sevme Sanatı|1956
Erich Fromm|Özgürlükten Kaçış|1941
Erich Fromm|Sahip Olmak ya da Olmak|1976
Dale Carnegie|Dostlar Edinme ve İnsanları Etkileme Sanatı|1936
Stephen R. Covey|Etkili İnsanların 7 Alışkanlığı|1989
Napoleon Hill|Düşün ve Zengin Ol|1937
James Clear|Atomik Alışkanlıklar|2018
Mihaly Csikszentmihalyi|Akış|1990
Carol Dweck|Mindset|2006
Eckhart Tolle|Şimdinin Gücü|1997
Robert Cialdini|Etki|1984
Malcolm Gladwell|Aykırı Değerler|2008
Malcolm Gladwell|Tipping Point|2000
Malcolm Gladwell|Blink|2005
Cal Newport|Derin Çalışma|2016
Angela Duckworth|Azim|2016
Susan Cain|Sessiz Güç|2012
Abraham Maslow|İnsan Olmanın Psikolojisi|1954
Alfred Adler|İnsanı Tanıma Sanatı|1927
Ivan Pavlov|Koşullu Refleksler|1927
B. F. Skinner|Walden İki|1948
Irvin Yalom|Nietzsche Ağladığında|1992
Irvin Yalom|Sevginin Celladı|1989
Irvin Yalom|Existential Psikoterapi|1980
Brené Brown|Kusursuzluğun Armağanları|2010
Marshall Rosenberg|Şiddetsiz İletişim|1999
Thich Nhat Hanh|Barış Her Adımda|1991
Gary Chapman|Beş Sevgi Dili|1992
Daniel Goleman|Duygusal Zekâ|1995
Nassim Nicholas Taleb|Kara Kuğu|2007
Steven Pinker|Boş Levha|2002
Jordan Peterson|12 Yaşam Kuralı|2018
""",
"Bilgisayar ve Yazılım": """
Robert C. Martin|Temiz Kod|2008
Robert C. Martin|Temiz Mimari|2017
Robert C. Martin|Temiz Kodlayıcı|2011
Martin Fowler|Refactoring|1999
Martin Fowler|Kurumsal Uygulama Mimarisi Kalıpları|2002
Erich Gamma|Tasarım Desenleri|1994
Joshua Bloch|Etkili Java|2001
Brian Goetz|Uygulamada Java Eşzamanlılığı|2006
Herbert Schildt|Java: Eksiksiz Başvuru Kitabı|1996
Cay Horstmann|Core Java|1996
Bruce Eckel|Thinking in Java|1998
Kathy Sierra|Head First Java|2003
Andrew Hunt|Pragmatik Programcı|1999
Steve McConnell|Code Complete|1993
Frederick Brooks|Efsanevi Adam-Ay|1975
Donald Knuth|Bilgisayar Programlama Sanatı|1968
Thomas H. Cormen|Algoritmalara Giriş|1990
Robert Sedgewick|Algoritmalar|1983
Andrew S. Tanenbaum|Modern İşletim Sistemleri|1992
Andrew S. Tanenbaum|Bilgisayar Ağları|1981
Abraham Silberschatz|İşletim Sistemi Kavramları|1983
Ramez Elmasri|Veritabanı Sistemleri Temelleri|1989
Martin Kleppmann|Veri Yoğun Uygulamalar Tasarlamak|2017
Eric Evans|Alan Odaklı Tasarım|2003
Kent Beck|Test Güdümlü Geliştirme|2002
Gene Kim|Phoenix Projesi|2013
Eric Matthes|Python Crash Course|2015
Mark Lutz|Learning Python|1999
Al Sweigart|Python ile Sıkıcı İşleri Otomatikleştirin|2015
Stuart Russell|Yapay Zekâ: Modern Bir Yaklaşım|1995
Ian Goodfellow|Derin Öğrenme|2016
Brian Kernighan|C Programlama Dili|1978
Bjarne Stroustrup|C++ Programlama Dili|1985
Marijn Haverbeke|Eloquent JavaScript|2011
Alan Cooper|Tutsaklar Akıl Hastanesini Yönetiyor|1999
Scott Chacon|Pro Git|2009
Neal Ford|Yazılım Mimarisinin Temelleri|2020
Sam Newman|Mikroservis Mimarisi|2015
""",
"Çocuk ve Gençlik": """
Antoine de Saint-Exupéry|Küçük Prens: Çocuk Baskısı|1943
Astrid Lindgren|Pippi Uzun Çorap|1945
Astrid Lindgren|Kardeşim Aslan Yürek|1973
Astrid Lindgren|Çatıdaki Karlsson|1955
J. K. Rowling|Harry Potter ve Felsefe Taşı|1997
J. K. Rowling|Harry Potter ve Sırlar Odası|1998
J. K. Rowling|Harry Potter ve Azkaban Tutsağı|1999
J. K. Rowling|Harry Potter ve Ateş Kadehi|2000
Roald Dahl|Charlie'nin Çikolata Fabrikası|1964
Roald Dahl|Matilda|1988
Roald Dahl|Cadılar|1983
Roald Dahl|Dev Şeftali|1961
Lewis Carroll|Aynanın İçinden|1871
Lucy Maud Montgomery|Yeşil Çatılı Ev'de Anne|1908
Johanna Spyri|Heidi|1881
Hector Malot|Sefiller Çocuğu|1878
Jules Verne|Çocuk Kaptan|1878
Mark Twain|Prens ile Dilenci: Gençlik Baskısı|1881
Rudyard Kipling|Orman Kitabı|1894
Frances Hodgson Burnett|Sırlı Bahçe|1911
Michael Ende|Cim Cim Cadı|1980
Cornelia Funke|Mürekkep Yürek|2003
Rick Riordan|Percy Jackson: Şimşek Hırsızı|2005
Lemony Snicket|Talihsiz Olaylar Dizisi: Kötü Başlangıç|1999
Roald Dahl|Fantastik Bay Fox|1970
Ömer Seyfettin|Kaşağı|1913
Ömer Seyfettin|Falaka|1914
Ömer Seyfettin|Pembe İncili Kaftan|1914
Aziz Nesin|Hayvanlar Alemi|1950
Cahit Uçuk|Kara Kedi: Çocuk Öyküleri|1960
Muzaffer İzgü|Kırmızı Balık|1980
Kemalettin Tuğcu|Aşk Doktoru|1960
Kemalettin Tuğcu|Kırmızı Gül|1963
Ayşe Kulin|Çocuk Kalbi|1999
Selçuk Altun|Yer Altı Müzesi|2001
Mustafa Ruhi Şirin|Kuşlar Gelince|2001
Sevim Ak|Tombik Kuş|2005
Sabahattin Ali|Çocuk Öyküleri|1950
Christine Nöstlinger|Mini ve Bir Zamanlar|1972
Jostein Gaarder|Sofie'nin Dünyası|1991
""",
"Şiir ve Tiyatro": """
Nazım Hikmet|Bütün Şiirleri|1936
Nazım Hikmet|Kuvâ-yi Milliye|1968
Orhan Veli Kanık|Bütün Şiirleri|1945
Cemal Süreya|Üvercinka|1958
Cemal Süreya|Sıcak Nal|1973
Edip Cansever|Yerçekimli Karanfil|1957
Ahmet Haşim|Piyale|1926
Yahya Kemal Beyatlı|Kendi Gök Kubbemiz|1961
Necip Fazıl Kısakürek|Çile|1962
Attilâ İlhan|Sisler Bulvarı|1954
Ahmed Arif|Hasretinden Prangalar Eskittim|1968
Turgut Uyar|Dünyanın En Güzel Arabistanı|1959
İlhan Berk|Güzel Irmak|1959
Sezai Karakoç|Körfez|1959
Can Yücel|Sevgi Duvarı|1973
Fazıl Hüsnü Dağlarca|Havaya Çizilen Dünya|1950
Melih Cevdet Anday|Telgrafhane|1952
Behçet Necatigil|Eski Toprak|1958
Ömer Hayyam|Rubailer|1100
Mevlana|Mesnevi|1273
Yunus Emre|Divan|1320
Fuzuli|Leyla ile Mecnun|1536
Şeyh Galip|Hüsn ü Aşk|1782
Pablo Neruda|Seçme Şiirler|1950
Charles Baudelaire|Paris Sıkıntısı|1869
Arthur Rimbaud|Cehennemde Bir Mevsim|1873
Walt Whitman|Çimen Yaprakları|1855
Federico García Lorca|Çingene Romansları|1928
Fernando Pessoa|Seçme Şiirler|1934
T. S. Eliot|Çorak Ülke|1922
Rainer Maria Rilke|Duino Ağıtları|1923
Sophokles|Kral Oidipus|-429
Euripides|Medeia|-431
Aiskhylos|Zincire Vurulmuş Prometheus|-460
Henrik Ibsen|Bir Bebek Evi|1879
Samuel Beckett|Godot'yu Beklerken|1952
Eugène Ionesco|Gergedan|1959
Haldun Taner|Keşanlı Ali Destanı|1964
Orhan Asena|Hürrem Sultan|1966
""",
}
