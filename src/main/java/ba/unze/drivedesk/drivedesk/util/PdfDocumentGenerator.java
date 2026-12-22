package ba.unze.drivedesk.drivedesk.util;

import ba.unze.drivedesk.drivedesk.model.CandidateDocumentItem;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentSummary;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Generator validnih, višenamjenskih i višestraničnih PDF 1.4 dokumenata
 * sa autentičnim propisima i zvaničnim obrascima za autoškole u Bosni i Hercegovini.
 */
public final class PdfDocumentGenerator {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final int LINES_FIRST_PAGE = 38;
    private static final int LINES_NEXT_PAGE = 43;

    private PdfDocumentGenerator() {
    }

    /**
     * 1. Pravilnik o načinu i uslovima organizovanja ispita za vozača motornih vozila (BiH)
     */
    public static byte[] buildRulebookBiH(LocalDate date) {
        List<String> lines = List.of(
                "CLAN 1. (Predmet i primjena pravilnika)",
                "Ovim pravilnikom uredjuju se uslovi, nacin organizovanja, polaganja i",
                "ocjenjivanja ispita za vozaca motornih vozila svih kategorija na",
                "teritoriji Bosne i Hercegovine, u skladu sa vazecim drzavnim i",
                "entitetskim/kantonalnim propisima o sigurnosti saobracaja.",
                "",
                "CLAN 2. (Uslovi za pristupanje ispitu iz poznavanja propisa)",
                "1) Kandidat moze pristupiti polaganju teorijskog dijela ispita iz",
                "   poznavanja propisa o sigurnosti saobracaja na putevima ukoliko je:",
                "   - Navrsio propisane godine zivota za trazenu kategoriju;",
                "   - Dostavio vazece ljekarsko uvjerenje o zdravstvenoj sposobnosti",
                "     (ne starije od 12 mjeseci za A/B, odnosno 6 mjeseci za C/D);",
                "   - Zavrsio teorijsku nastavu u trajanju od najmanje 28 casova;",
                "   - Prilozio kopiju licne karte, CIPS potvrdu i dokaz o uplati takse.",
                "",
                "CLAN 3. (Ispit iz pruzanja prve pomoci)",
                "1) Prije pristupanja prakticnom dijelu vozackog ispita, kandidat je",
                "   duzan zavrsiti obuku i poloziti ispit iz pruzanja prve pomoci",
                "   licima povrijedjenim u saobracajnoj nezgodi u organizaciji Crvenog",
                "   kriza u Bosni i Hercegovini.",
                "2) Potvrda o polozenom ispitu iz prve pomoci trajno se evidentira u",
                "   dosijeu kandidata i uslov je za prijavu prakticne voznje.",
                "",
                "CLAN 4. (Prakticni dio ispita iz upravljanja motornim vozilom)",
                "1) Pravo izlaska na prakticni ispit stice kandidat koji je uspjesno",
                "   polozio teorijski ispit i prvu pomoc, te zavrsio prakticnu obuku:",
                "   - B kategorija: minimalno 35 nastavnih casova (poligon + grad);",
                "   - A / A1 kategorija: minimalno 15-20 nastavnih casova;",
                "   - C / C1 / D kategorija: prema programu nadogradnje kategorije.",
                "2) Prakticni ispit provodi se na ispitnom poligonu (radnje sa",
                "   vozilom) i u javnom gradskom i vangradskom saobracaju pred",
                "   ovlastenom ispitnom komisijom u trajanju od najmanje 35 minuta.",
                "",
                "CLAN 5. (Bodovanje i kriteriji prolaznosti)",
                "1) Teorijski ispit (test poznavanja propisa):",
                "   - Test sadrzi 40 pitanja (propisi, znakovi, raskrsnice);",
                "   - Ukupan zbir iznosi 120 bodova; za prolaznost je potrebno",
                "     ostvariti najmanje 108 bodova (90% tacnih odgovora);",
                "   - Pogresno rjesenje saobracajne raskrsnice donosi -5 bodova.",
                "2) Prakticni ispit (upravljanje motornim vozilom):",
                "   - Ocjenjivanje se vrsi evidentiranjem laksih gresaka (dozvoljeno",
                "     najvise 10 negativnih bodova) i eliminatornih gresaka;",
                "   - Eliminatorne greske: prolazak na crveno svjetlo, oduzimanje",
                "     prava prvenstva prolaza, ugrozavanje pjesaka, intervencija",
                "     instruktora/komisije na duplim komandama ili sudar.",
                "",
                "CLAN 6. (Ponovni izlazak i rokovi vazenja)",
                "1) Kandidat koji ne polozi pojedini dio ispita moze ponovo prijaviti",
                "   izlazak najranije nakon isteka zakonskog roka za ponavljanje.",
                "2) Polozeni teorijski dio ispita vazi najduze 12 mjeseci od dana",
                "   polaganja, u kojem roku kandidat mora poloziti i prakticni ispit."
        );
        return createMultiPagePdf(
                "PRAVILNIK O NACINU I USLOVIMA ORGANIZOVANJA ISPITA ZA VOZACA (BiH)",
                "Sluzbeni normativni okvir za polaganje vozackih ispita u BiH",
                date,
                lines
        );
    }

    /**
     * 2. Zakon o osnovama sigurnosti saobraćaja na putevima u BiH (ZOOBS) - Izvod za kandidate
     */
    public static byte[] buildZoobsExtractBiH(LocalDate date) {
        List<String> lines = List.of(
                "POGLAVLJE I - OPCA PRAVILA I OGRANICENJA BRZINE U BiH",
                "1) Na putevima u Bosni i Hercegovini vaze opca ogranicenja brzine",
                "   osim ako saobracajnim znakom nije drugacije odredjeno:",
                "   - U naseljenom mjestu: do 50 km/h (zona skole 30 km/h);",
                "   - Na putu van naselja: do 80 km/h;",
                "   - Na brzom putu (putu rezervisanom za motorna vozila): 100 km/h;",
                "   - Na autoputu: do 130 km/h.",
                "2) Vozac je duzan brzinu prilagoditi stanju puta, vidljivosti,",
                "   gustini saobracaja i atmosferskim prilikama.",
                "",
                "POGLAVLJE II - OGRANICENJA ZA MLADE VOZACE (POCETNIKE)",
                "1) Osoba koja je prvi put stekla vozacku dozvolu B kategorije u",
                "   trajanju od dvije (2) godine smatra se vozacem pocetnikom:",
                "   - Obavezno isticanje propisanog znaka 'P' na prednjem i zadnjem",
                "     vjetrobranskom staklu vozila;",
                "   - Apsolutna zabrana alkohola u krvi: 0,0 g/kg (nulta tolerancija);",
                "   - Za vozace mladje od 21 godine vazi zabrana upravljanja vozilom",
                "     u periodu od 23:00 do 05:00 sati bez prisustva pratioca koji ima",
                "     najmanje 25 godina i vozacku dozvolu najmanje 3 godine.",
                "",
                "POGLAVLJE III - OBAVEZNA OPREMA U VOZILU",
                "Svako putnicko motorno vozilo (B kategorija) mora posjedovati:",
                "   [x] Rezervni tocak (ili originalni set za brzu popravku gume);",
                "   [x] Sigurnosni trougao za oznacavanje zaustavljenog vozila;",
                "   [x] Reflektirajuci sigurnosni prsluk u kabini vozila;",
                "   [x] Kutiju prve pomoci sa vazecim rokom trajanja sadrzaja;",
                "   [x] Set rezervnih sijalica i osiguraca;",
                "   [x] Uze ili krutu polugu za vucu vozila;",
                "   [x] Zimsku opremu u periodu od 01. novembra do 01. aprila.",
                "",
                "POGLAVLJE IV - KAZNENI BODOVI I ZASTITNE MJERE",
                "1) Uz novcanu kaznu za teze prekrsaje (prekoracenje brzine preko",
                "   20 km/h, prolazak kroz crveno svjetlo, voznja pod uticajem",
                "   alkohola ili koristenje mobitela bez hands-free uredjaja)",
                "   izricu se 1 ili 2 kaznena boda u jedinstvenom registru.",
                "2) Sa 7 kaznenih bodova u roku od 12 mjeseci vozac se upucuje na",
                "   obavezno predavanje o posljedicama saobracajnih nezgoda.",
                "3) Sa 10 kaznenih bodova vozacu se oduzima vozacka dozvola na",
                "   period od 30 dana uz obaveznu ponovnu provjeru poznavanja propisa.",
                "4) Vezanje sigurnosnog pojasa na svim sjedistima i ukljucena kratka",
                "   ili dnevna svjetla tokom cijelog dana obavezni su na svim putevima."
        );
        return createMultiPagePdf(
                "ZAKON O OSNOVAMA SIGURNOSTI SAOBRACAJA U BiH (ZOOBS) - IZVOD",
                "Pregled najvaznijih pravila, opreme i kaznenih odredbi za kandidate",
                date,
                lines
        );
    }

    /**
     * 3. Prijava za polaganje vozačkog ispita - Obrazac BiH
     */
    public static byte[] buildExamApplicationForm(LocalDate date) {
        List<String> lines = List.of(
                "BOSNA I HERCEGOVINA - NADLEZNO MINISTARSTVO / ISPITNI CENTAR",
                "OBRAZAC PRIJAVE ZA POLAGANJE VOZACKOG ISPITA",
                "------------------------------------------------------------------------",
                "1. LICNI PODACI KANDIDATA:",
                "   Ime i prezime kandidata : ____________________________________________",
                "   Ime jednog roditelja    : ____________________________________________",
                "   JMBG                    : [ _ _ _ _ _ _ _ _ _ _ _ _ _ ]",
                "   Datum i mjesto rodjenja : ______________  Opstina/Grad: ______________",
                "   Adresa prebivalista     : ____________________________________________",
                "   Kontakt telefon / Email : _____________________ / ____________________",
                "",
                "2. KATEGORIJA I VRSTA ISPITA:",
                "   Kategorija vozila:  [ ] A   [ ] A1   [ ] B   [ ] C1   [ ] C   [ ] D",
                "   Prijavljujem ispit iz:",
                "      [ ] Poznavanja propisa o sigurnosti saobracaja (Teorijski dio)",
                "      [ ] Pruzanja prve pomoci povrijedjenima u saobracajnoj nezgodi",
                "      [ ] Upravljanja motornim vozilom (Prakticni dio - voznja)",
                "   Izlazak na ispit:   [ ] Prvi izlazak   [ ] Ponovni izlazak (br. ____)",
                "",
                "3. EVIDENCIJA OBUKE I OBAVEZNA DOKUMENTACIJA:",
                "   Naziv auto-skole        : DriveDesk Auto Skola BiH",
                "   Broj potvrde o zavrsenoj obuci : __________________ Datum: ___________",
                "   Ljekarsko uvjerenje br.        : __________________ Izdano: __________",
                "   Zdravstvena ustanova           : ____________________________________",
                "   Potvrda Crvenog kriza (1.pomoc): __________________ Datum: ___________",
                "   Dokaz o uplati ispitne takse   : [ ] Prilozeno   Iznos: _________ KM",
                "",
                "4. IZJAVA I OVJERA:",
                "   Pod punom moralnom i materijalnom odgovornoscu izjavljujem da su svi",
                "   navedeni podaci tacni te da nema zakonskih smetnji za polaganje.",
                "",
                "   Datum prijave: __.__.20__. god.     Potpis kandidata: ________________",
                "",
                "   M.P. (Pecat auto-skole)            Ovlastena osoba auto-skole:",
                "   [                     ]            __________________________________"
        );
        return createMultiPagePdf(
                "PRIJAVA ZA POLAGANJE VOZACKOG ISPITA - OBRAZAC BiH",
                "Zvanicni obrazac prijave kandidata za ispitni centar u BiH",
                date,
                lines
        );
    }

    /**
     * 4. Evidencioni karton praktične obuke kandidata (35 časova)
     */
    public static byte[] buildTrainingLogPdf(LocalDate date) {
        List<String> lines = new ArrayList<>();
        lines.add("Auto-skola: DriveDesk d.o.o. BiH          Skolska godina: 2026.");
        lines.add("Kandidat  : ___________________________   JMBG: _______________________");
        lines.add("Instruktor: ___________________________   Kategorija: [ B ]  Vozilo: ____");
        lines.add("------------------------------------------------------------------------");
        lines.add("Br. | Datum      | Km predj. | Poligon/Grad (Ocjena 1-5) | Potpis instr.");
        lines.add("------------------------------------------------------------------------");
        String[] topics = {
                "Upoznavanje vozila i polazak",
                "Poligon - pravolinijsko kret.",
                "Poligon - parkiranje bocno",
                "Poligon - parkiranje u garazu",
                "Poligon - polukruzno okret.",
                "Grad - mirnije ulice",
                "Grad - promjena stepena pr.",
                "Grad - raskrsnice bez semaf.",
                "Grad - semaforizirane rask.",
                "Grad - prestrojavanje",
                "Grad - kruzni tokovi",
                "Grad - jednosmjerne ulice",
                "Grad - gust saobracaj (spic)",
                "Grad - zaustavljanje/parkir.",
                "Grad - voznja unazad i nagib",
                "Vangradska cesta - preticanje",
                "Vangradska cesta - krivine",
                "Brza cesta / prikljucivanje",
                "Nocna voznja i duga svjetla",
                "Voznja u uslovima kise/magle",
                "Eko i defanzivna voznja",
                "Samostalno pracenje znakova",
                "Kompleksne raskrsnice i tram.",
                "Ponavljanje poligona - paket",
                "Simulacija ispitne rute I",
                "Simulacija ispitne rute II",
                "Ispravljanje uocenih gresaka",
                "Gradska ruta - zona centra",
                "Parkiranje izmedju vozila",
                "Polazak pod rucnom na usponu",
                "Reakcija na pjesake/bicik.",
                "Brza procjena prvenstva",
                "Simulacija ispitne rute III",
                "Generalna proba prije ispita",
                "Zavrsna provjera spremnosti"
        };
        for (int i = 0; i < topics.length; i++) {
            String num = String.format("%02d", i + 1);
            String topic = topics[i].length() > 25 ? topics[i].substring(0, 25) : String.format("%-25s", topics[i]);
            lines.add(num + "  | __.__.2026 | ____ km   | " + topic + " | _____________");
        }
        lines.add("------------------------------------------------------------------------");
        lines.add("Ukupno realizovano: ____ / 35 casova    Ukupna kilometraza: _________ km");
        lines.add("Ocjena spremnosti kandidata za ispit: [ ] Spreman   [ ] Dodatni casovi");
        lines.add("Potpis instruktora: ___________________  Potpis kandidata: _____________");

        return createMultiPagePdf(
                "EVIDENCIONI KARTON PRAKTICNE OBUKE KANDIDATA (35 CASOVA)",
                "Knjiga evidencije prakticne nastave upravljanja motornim vozilom",
                date,
                lines
        );
    }

    /**
     * Sačuvan kompatibilni alias za ranije pozive/testove.
     */
    public static byte[] buildMedicalAndFirstAidGuide(LocalDate date) {
        return buildZoobsExtractBiH(date);
    }

    public static byte[] buildTrainingLogBiHTemplate(LocalDate date) {
        List<String> lines = new ArrayList<>();
        lines.add("DRIVEDESK RADNI PREDLOZAK - EVIDENCIJA PRAKTICNE OBUKE");
        lines.add("Nije sluzbeni obrazac; voditi evidenciju po vazecem programu i pravilima.");
        lines.add("Osnova: Pravilnik o osposobljavanju, SG BiH 46/12, 12/18 i kasnije izmjene.");
        lines.add("Kandidat: __________________________  JMBG: __________________________");
        lines.add("Instruktor: ________________________  Kategorija: ____________________");
        lines.add("Vozilo/reg. oznaka: __________________  Auto-skola: ___________________");
        lines.add("Red | Datum | Trajanje | Tema/ishod casa | Km | Potpis kandidata/instr.");
        lines.add("------------------------------------------------------------------------");
        for (int lesson = 1; lesson <= 35; lesson++) {
            lines.add(String.format("%02d   | __.__.____ | ______ | __________________ | ____ | _____________", lesson));
        }
        lines.add("------------------------------------------------------------------------");
        lines.add("B kategorija: 35 nastavnih casova; uz raniju A, A1 ili B1 dozvolu: 25.");
        lines.add("Za B vozilo s automatskim prijenosom mogu vaziti posebni uslovi (16/21).");
        lines.add("Ukupno: ______ casova  Zavrseno dana: __.__.____  Potpis/pecat: ________");
        lines.add("Izvor: SG BiH 35/26, izmjena clana 11. Pravilnika o osposobljavanju.");
        return createMultiPagePdf("EVIDENCIONI KARTON PRAKTICNE OBUKE - 35 CASOVA BiH",
                "DriveDesk interni radni predlozak za B kategoriju", date, lines);
    }

    public static byte[] buildExamApplicationBiHTemplate(LocalDate date) {
        List<String> lines = List.of(
                "DRIVEDESK RADNI PREDLOZAK - PRIJAVA ZA ISPIT",
                "NIJE SLUZBENI OBRAZAC. Za predaju koristiti vazeci obrazac organa.",
                "Referentna struktura: Pravilnik o ispitima, SG BiH 46/12, Prilog 1.",
                "",
                "1. Ime i prezime: ____________________________________________________",
                "2. Ime jednog roditelja: _____________________________________________",
                "3. Datum/mjesto rodjenja i JMB: ______________________________________",
                "4. Drzavljanstvo: ____________________________________________________",
                "5. Zanimanje: ________________________________________________________",
                "6. Adresa stanovanja: ________________________________________________",
                "7. Kategorija/potkategorija: _________________________________________",
                "8. Auto-skola u kojoj je obavljeno osposobljavanje: ___________________",
                "9. Broj izlaska na ispit: ____________________________________________",
                "10. Ranije dozvole (kategorija, datum, broj): _________________________",
                "11. Mjera zabrane izdavanja/oduzimanja dozvole, ako postoji: _________",
                "",
                "Prijava za: [ ] propise  [ ] prvu pomoc  [ ] upravljanje vozilom",
                "Prilozi prema clanu 5: licna karta, zdravstveno uvjerenje, potvrde o",
                "osposobljavanju, dokaz o uplati i dokaz za raniju kategoriju, kada je",
                "primjenjivo. Tacan spisak potvrditi kod nadleznog organa.",
                "",
                "Izjava o nepostojanju zabrane upravljanja/polaganja: ________________",
                "Datum: ____________________  Potpis kandidata: ______________________"
        );
        return createMultiPagePdf("PRIJAVA ZA POLAGANJE VOZACKOG ISPITA BiH",
                "Interni predlozak prema strukturi Priloga 1; nije sluzbeni obrazac", date, lines);
    }

    public static byte[] buildExamRulesReferenceBiH(LocalDate date) {
        List<String> lines = List.of(
                "PREGLED ORGANIZACIJE ISPITA ZA VOZACE - BiH",
                "DriveDesk informativni pregled; mjerodavan je vazeci sluzbeni tekst.",
                "Osnova: Pravilnik o nacinu i uslovima organizovanja ispita, SG BiH 46/12.",
                "",
                "PRIJAVA I DOKUMENTACIJA",
                "Prilog 1 Pravilnika sadrzi podatke kandidata, kategoriju, autoskolu,",
                "ranije dozvole i podatke o prijavljenom dijelu ispita. Nadlezni organ",
                "provjerava potrebne dokaze i uslove prema kategoriji i vazecim pravilima.",
                "Ovaj sazetak nije zamjena za aktuelni obrazac niti upute nadleznog organa.",
                "",
                "ISPIT IZ PROPISA - A, A1, B I B1",
                "Pravilnik za navedene kategorije propisuje test od 40 pitanja,",
                "vrijeme rada 50 minuta i najvise 120 bodova; prag prolaznosti je 108.",
                "Za druge kategorije i izmjene provjeriti odgovarajuci prilog Pravilnika.",
                "",
                "PRVA POMOC",
                "Ispit provodi ovlasteni organizator prema pravilima i programu prve pomoci.",
                "Za navedene kategorije test ima 10 pitanja, traje 20 minuta, a za prolaz",
                "je potrebno najmanje 8 tacnih odgovora. Potvrde i izuzeci zavise od pravila.",
                "",
                "PRAKTICNI ISPIT",
                "Kandidat se ocjenjuje u upravljanju vozilom i radnjama koje propisuje",
                "program za trazenu kategoriju. Traje najmanje 25 min za A/A1/B/B1,",
                "odnosno najmanje 35 min za ostale kategorije. Prijavu termina, vozilo,",
                "ispitne uslove",
                "i dokumente unaprijed potvrditi kod nadleznog ispitnog organa.",
                "",
                "Napomena: broj pitanja, pragovi i postupci mogu zavisiti od kategorije",
                "i kasnijih izmjena. Prije polaganja provjerite sluzbeno glasilo i organ."
        );
        return createMultiPagePdf("PRAVILNIK O ORGANIZACIJI ISPITA BiH",
                "Informativni pregled propisa, SG BiH 46/12", date, lines);
    }

    public static byte[] buildZoobsBiHReference(LocalDate date) {
        List<String> lines = List.of(
                "ZOOBS BiH - INFORMATIVNI IZVOD ZA KANDIDATE",
                "DriveDesk sazetak; nije sluzbeni prepis niti zamjena za zakon.",
                "Izvor: nesluzbeni precisceni tekst Parlamenta BiH, juli 2026, uklj.",
                "izmjene SG BiH 35/26. Provjeriti kasnije izmjene prije upotrebe.",
                "",
                "OSPOSOBLJAVANJE (clan 5)",
                "Obuka se izvodi tako da kandidati usvoje pravila i etiku u saobracaju,",
                "ovladaju upravljanjem i steknu vjestine za sigurno ucesce u saobracaju.",
                "",
                "POTVRDE I ISPIT (clanovi 178a i 179)",
                "Autoškole, obrazovne ustanove i Crveni krst izdaju potvrde o uspjesno",
                "zavrsenoj obuci u okviru svojih nadleznosti. Polaganje organizuju",
                "nadlezni organi obrazovanja; komisija se sastoji od licenciranih",
                "ispitivaca. O polozenom vozackom ispitu izdaje se uvjerenje.",
                "",
                "DOKAZI I TESTOVI (clanovi 180 i 182)",
                "Kandidat za vrijeme upravljanja nosi propisane dokaze o zdravstvenoj",
                "sposobnosti i polozenom ispitu iz propisa. Ispitni testovi se formiraju",
                "iz jedinstvenog kataloga pitanja, a komisija ocjenjuje osposobljenost",
                "prema propisanom programu za trazenu kategoriju.",
                "",
                "Ovaj pregled obuhvata samo odabrane odredbe. Mjerodavan je puni zakon",
                "i podzakonski akti objavljeni u sluzbenim glasilima Bosne i Hercegovine."
        );
        return createMultiPagePdf("ZOOBS BiH - IZVOD ZA KANDIDATE",
                "Informativni sazetak odabranih odredbi Zakona", date, lines);
    }

    public static byte[] buildTrainingAgreementTemplate(LocalDate date) {
        List<String> lines = List.of(
                "UGOVOR O OSPOSOBLJAVANJU KANDIDATA - RADNI PREDLOZAK",
                "Interni predlozak. Prilagoditi propisima i podacima ovlastene auto-skole.",
                "",
                "Zakljucen dana __.__.____ u __________________ izmedju:",
                "Auto-skola: __________________________, ID/JIB: ______________________",
                "Adresa: ______________________________, zastupnik: _________________",
                "i kandidata: __________________________, JMBG: ______________________",
                "Adresa/telefon: ______________________________________________________",
                "",
                "Clan 1 - Predmet: osposobljavanje za kategoriju/potkategoriju ________",
                "u skladu s vazecim programom i propisima Bosne i Hercegovine.",
                "Clan 2 - Auto-skola organizuje nastavu, evidenciju i osposobljavanje",
                "putem odgovarajucih ovlastenih predavaca i instruktora.",
                "Clan 3 - Kandidat daje tacne podatke, prisustvuje nastavi i postupa",
                "po uputama radi bezbjednosti. Konkretni uslovi obuke se evidentiraju.",
                "Clan 4 - Cijena, nacin placanja i eventualni dodatni troskovi:",
                "_______________________________________________________________ KM.",
                "Clan 5 - Trajanje, raskid, obrada licnih podataka i prigovori uredjuju",
                "se prema vazecim propisima i pravilima auto-skole.",
                "Ugovorne strane su procitale i prihvatile uslove.",
                "Kandidat: ____________________  Auto-skola: ____________________",
                "Napomena: predlozak nije pravni savjet niti unaprijed ovjeren ugovor."
        );
        return createMultiPagePdf("UGOVOR O OSPOSOBLJAVANJU KANDIDATA BiH",
                "Interni predlozak za pregled i popunjavanje", date, lines);
    }

    public static byte[] buildTrainingCompletionCertificateTemplate(LocalDate date) {
        List<String> lines = List.of(
                "POTVRDA O ZAVRSENOJ OBUCI - RADNI PREDLOZAK",
                "Nije sluzbena isprava bez ovlastenog izdavaoca, provjere i potpisa.",
                "",
                "Auto-skola: _________________________________________________________",
                "Broj potvrde: _______________________ Datum izdavanja: ______________",
                "",
                "Potvrdjuje se da je kandidat/kandidatkinja:",
                "Ime i prezime: __________________________ JMBG: ____________________",
                "zavrsio/la osposobljavanje za kategoriju/potkategoriju: ______________",
                "u oblastima (oznaciti): [ ] propisi [ ] prva pomoc [ ] upravljanje",
                "Evidencija/period obuke: od __.__.____ do __.__.____",
                "Broj evidentiranih casova: __________",
                "",
                "Ovaj obrazac je samo interni nacrt. Potvrdu izdaje nadlezna auto-skola",
                "samo nakon provjere stvarno realizovanog programa i evidencije.",
                "",
                "Ovlasteno lice: __________________  Potpis: ______________  M.P."
        );
        return createMultiPagePdf("POTVRDA O ZAVRSENOJ OBUCI BiH",
                "Interni predlozak - nije sluzbeno uvjerenje", date, lines);
    }

    public static byte[] buildCandidateDossierPdf(CandidateDocumentSummary candidate, String phone, LocalDate issueDate) {
        LocalDate issued = issueDate == null ? LocalDate.now() : issueDate;
        List<String> lines = new ArrayList<>();
        lines.add("DRIVEDESK - DOSIJE DOKUMENTACIJE KANDIDATA");
        lines.add("INTERNI IZVJESTAJ | Datum izdavanja: " + issued.format(DATE_FMT));
        lines.add("");
        lines.add("Kandidat: " + candidate.getFullName());
        lines.add("JMBG: " + (candidate.getJmbg() == null ? "-" : candidate.getJmbg()));
        lines.add("Telefon: " + (phone == null || phone.isBlank() ? "-" : phone));
        lines.add("");
        lines.add("STATUS OBAVEZNIH DOKUMENATA");
        List<CandidateDocumentItem> items = candidate.getItems() == null ? List.of() : candidate.getItems();
        for (int index = 0; index < 8; index++) {
            if (index >= items.size()) {
                lines.add(String.format("%02d. Obavezni dokument (naziv nije definisan u bazi) | NEDOSTAJE", index + 1));
                continue;
            }
            CandidateDocumentItem item = items.get(index);
            String status = item.isSubmitted() ? "DOSTAVLJENO" : "NEDOSTAJE";
            String submissionDate = item.getSubmissionDate() == null ? "" : " - " + item.getSubmissionDate().format(DATE_FMT);
            lines.add(String.format("%02d. %s | %s%s", index + 1, item.getDocumentName(), status, submissionDate));
        }
        lines.add("");
        lines.add("Napomena instruktora:");
        lines.addAll(wrapText(candidate.getNote() == null || candidate.getNote().isBlank()
                ? "Nema napomene." : candidate.getNote(), 78));
        lines.add("");
        lines.add("Izvjestaj je generisan iz evidencije DriveDesk-a i nije zamjena za");
        lines.add("izvorne dokumente, potvrde nadleznih organa ili sluzbeni dosije.");
        return createMultiPagePdf("DOSJE KANDIDATA - " + candidate.getFullName(),
                "Pregled statusa obavezne dokumentacije", issued, lines);
    }

    public static byte[] buildGenericDocumentPdf(String title, String subtitle, String description, LocalDate date) {
        List<String> lines = new ArrayList<>();
        if (description != null && !description.isBlank()) {
            lines.add("Opis dokumenta:");
            lines.addAll(wrapText(description, 72));
            lines.add("");
        }
        lines.add("Ovaj dokument je pohranjen u DriveDesk sistemu za upravljanje auto-skolom.");
        lines.add("Datum izdavanja / arhiviranja: " + (date != null ? date.format(DATE_FMT) : LocalDate.now().format(DATE_FMT)));
        return createMultiPagePdf(
                title == null || title.isBlank() ? "DRIVEDESK DOKUMENT" : title,
                subtitle == null || subtitle.isBlank() ? "DriveDesk Auto Skola - Bosna i Hercegovina" : subtitle,
                date,
                lines
        );
    }

    public static byte[] createPdf(String title, String subtitle, LocalDate date, List<String> bodyLines) {
        return createMultiPagePdf(title, subtitle, date, bodyLines);
    }

    public static byte[] createMultiPagePdf(String title, String subtitle, LocalDate date, List<String> bodyLines) {
        LocalDate effectiveDate = date == null ? LocalDate.now() : date;
        List<String> safeBody = bodyLines == null ? List.of() : bodyLines;

        List<List<String>> pages = new ArrayList<>();
        int index = 0;
        while (index < safeBody.size() || pages.isEmpty()) {
            int limit = pages.isEmpty() ? LINES_FIRST_PAGE : LINES_NEXT_PAGE;
            int end = Math.min(index + limit, safeBody.size());
            pages.add(safeBody.subList(index, end));
            index = end;
            if (index >= safeBody.size()) {
                break;
            }
        }

        int totalPages = pages.size();
        // Object layout:
        // 1: Catalog
        // 2: Pages
        // 3: Font F1 (Courier)
        // 4: Font F2 (Courier-Bold)
        // For each page i (0..totalPages-1):
        //   pageObj = 5 + i*2
        //   contentObj = 5 + i*2 + 1
        List<Integer> pageObjectIds = new ArrayList<>();
        for (int i = 0; i < totalPages; i++) {
            pageObjectIds.add(5 + i * 2);
        }

        StringBuilder kids = new StringBuilder();
        for (int pid : pageObjectIds) {
            if (!kids.isEmpty()) {
                kids.append(' ');
            }
            kids.append(pid).append(" 0 R");
        }

        List<String> objects = new ArrayList<>();
        objects.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        objects.add("2 0 obj\n<< /Type /Pages /Kids [" + kids + "] /Count " + totalPages + " >>\nendobj\n");
        objects.add("3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>\nendobj\n");
        objects.add("4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier-Bold >>\nendobj\n");

        for (int i = 0; i < totalPages; i++) {
            int pageObjId = 5 + i * 2;
            int contentObjId = pageObjId + 1;
            String streamStr = buildPageStream(title, subtitle, effectiveDate, pages.get(i), i + 1, totalPages);
            byte[] contentBytes = streamStr.getBytes(StandardCharsets.US_ASCII);

            objects.add(pageObjId + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents "
                    + contentObjId + " 0 R /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> >>\nendobj\n");
            objects.add(contentObjId + " 0 obj\n<< /Length " + contentBytes.length + " >>\nstream\n"
                    + new String(contentBytes, StandardCharsets.US_ASCII) + "endstream\nendobj\n");
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeAscii(out, "%PDF-1.4\n");

        List<Integer> offsets = new ArrayList<>();
        for (String obj : objects) {
            offsets.add(out.size());
            writeAscii(out, obj);
        }

        int xrefStart = out.size();
        writeAscii(out, "xref\n");
        writeAscii(out, "0 " + (objects.size() + 1) + "\n");
        writeAscii(out, "0000000000 65535 f \n");
        for (int offset : offsets) {
            writeAscii(out, String.format("%010d 00000 n \n", offset));
        }
        writeAscii(out, "trailer\n<< /Size " + (objects.size() + 1) + " /Root 1 0 R >>\n");
        writeAscii(out, "startxref\n" + xrefStart + "\n%%EOF\n");
        return out.toByteArray();
    }

    private static String buildPageStream(String title,
                                          String subtitle,
                                          LocalDate effectiveDate,
                                          List<String> pageLines,
                                          int pageNum,
                                          int totalPages) {
        StringBuilder stream = new StringBuilder();
        stream.append("BT\n");
        if (pageNum == 1) {
            stream.append("/F2 10 Tf 48 795 Td (DRIVEDESK AUTO SKOLA - BOSNA I HERCEGOVINA) Tj\n");
            stream.append("/F1 9 Tf 370 0 Td (Datum: ").append(escapePdf(effectiveDate.format(DATE_FMT))).append(") Tj\n");
            stream.append("-370 -22 Td /F2 12 Tf (").append(escapePdf(truncate(toAscii(title), 68))).append(") Tj\n");
            stream.append("0 -16 Td /F1 9 Tf (").append(escapePdf(truncate(toAscii(subtitle), 82))).append(") Tj\n");
            stream.append("0 -12 Td (__________________________________________________________________________) Tj\n");
            stream.append("0 -22 Td /F1 9 Tf\n");
        } else {
            stream.append("/F2 9 Tf 48 795 Td (")
                    .append(escapePdf(truncate(toAscii(title), 58)))
                    .append(" - nastavak) Tj\n");
            stream.append("/F1 9 Tf 370 0 Td (Datum: ").append(escapePdf(effectiveDate.format(DATE_FMT))).append(") Tj\n");
            stream.append("-370 -14 Td (__________________________________________________________________________) Tj\n");
            stream.append("0 -22 Td /F1 9 Tf\n");
        }

        for (String rawLine : pageLines) {
            String safeLine = escapePdf(truncate(toAscii(rawLine == null ? "" : rawLine), 82));
            stream.append("(").append(safeLine).append(") Tj 0 -15 Td\n");
        }

        stream.append("ET\n");
        stream.append("BT /F1 8 Tf 48 34 Td (Generisano kroz DriveDesk sistem - dokumentacija auto-skole BiH | Stranica ")
                .append(pageNum).append("/").append(totalPages).append(") Tj ET\n");
        return stream.toString();
    }

    private static void writeAscii(ByteArrayOutputStream out, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.US_ASCII);
        out.write(bytes, 0, bytes.length);
    }

    private static List<String> wrapText(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        String[] words = text.trim().split("\\s+");
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            if (current.length() + word.length() + 1 > maxWidth) {
                lines.add(current.toString());
                current.setLength(0);
            }
            if (!current.isEmpty()) {
                current.append(' ');
            }
            current.append(word);
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines;
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }

    public static String toAscii(String input) {
        if (input == null) {
            return "";
        }
        return input
                .replace("č", "c").replace("Č", "C")
                .replace("ć", "c").replace("Ć", "C")
                .replace("š", "s").replace("Š", "S")
                .replace("ž", "z").replace("Ž", "Z")
                .replace("đ", "d").replace("Đ", "D")
                .replaceAll("[^\\x20-\\x7E]", " ");
    }

    private static String escapePdf(String input) {
        return input
                .replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)");
    }
}
