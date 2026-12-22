package ba.unze.drivedesk.drivedesk.controller;

import java.util.HashMap;
import java.util.Map;

final class ProfileLanguage {
    private static final Map<String, String> ENGLISH = translations("""
            Moj profil|My profile
            Lični profil|Personal profile
            Sigurna vožnja. Bolja budućnost.|Safe driving. A better future.
            Administrator|Administrator
            Instruktor|Instructor
            Uloga u sistemu|System role
            Osnovne informacije|Basic information
            Vaši osnovni podaci|Your basic details
            Demo podaci za vizuelni prikaz|Sample details for visual preview
            Ime i prezime|Full name
            Korisničko ime|Username
            E-mail adresa|Email address
            Korisnička uloga|User role
            Telefon|Phone
            Datum registracije|Registration date
            Uredi|Edit
            Uloga i podaci|Role and details
            Vaša uloga u sistemu|Your role in the system
            Imate pristup administrativnom prikazu aplikacije.|You have access to the administration view.
            Pregled podataka i aktivnosti instruktora.|Overview of instructor details and activities.
            Statistika vašeg rada|Work statistics
            Pregled ključnih informacija|Key information at a glance
            Kandidata|Candidates
            KANDIDATI|CANDIDATES
            DANAS|TODAY
            ODRŽANO|COMPLETED
            UPLATE|PAYMENTS
            Časova danas|Lessons today
            Održanih časova|Completed lessons
            Uplata|Payments
            Statistika trenutno nije dostupna.|Statistics are currently unavailable.
            Brze akcije|Quick actions
            Najčešće korištene opcije|Frequently used options
            Kandidati|Candidates
            Moji kandidati|My candidates
            Instruktori|Instructors
            Časovi|Lessons
            Raspored|Schedule
            Ispiti|Exams
            Izvještaji|Reports
            Dokumentacija|Documents
            Postavke|Settings
            Postavke profila|Profile settings
            Izgled i prikaz profila|Profile appearance and display
            Nazad na profil|Back to profile
            Profilna slika|Profile picture
            Pozadinski banner|Background banner
            Kompaktan prikaz|Compact layout
            Smanjite razmake kartica.|Reduce spacing in cards.
            Jezik|Language
            Bosanski|Bosnian
            Engleski|English
            Tema|Theme
            Odaberite izgled profila.|Choose the profile appearance.
            Svijetla tema|Light theme
            Tamna tema|Dark theme
            Primjer podataka|Sample data
            Odaberite jezik prikaza profila.|Choose the profile display language.
            Uključeno|Enabled
            Prikažite karticu brzih akcija.|Show the quick actions card.
            Lični podaci|Personal details
            Uredi podatke|Edit details
            Račun|Account
            Opcije računa profila.|Profile account options.
            Promijeni lozinku|Change password
            Unesite podatke za promjenu lozinke|Enter password details
            Unesite staru lozinku|Enter current password
            Unesite novu lozinku|Enter new password
            Ponovite novu lozinku|Repeat new password
            Podaci za promjenu|Password details
            Trenutna lozinka|Current password
            Nova lozinka|New password
            Ponovi novu lozinku|Repeat new password
            Potvrda|Confirmation
            Jeste li sigurni da želite promijeniti lozinku?|Are you sure you want to change your password?
            Da|Yes
            Ne|No
            Zadani izgled|Default appearance
            Vratite početne postavke izgleda.|Restore the default appearance settings.
            Vrati zadano|Restore defaults
            Odaberi sliku|Choose picture
            Odaberi|Choose
            Zadana|Default
            Zadani|Default
            Promijeni banner|Change banner
            Nazad na postavke|Back to settings
            Obrazac za promjenu lozinke još nije dostupan.|The password change form is not available yet.
            Uredi profil|Edit profile
            Ažurirajte lične i kontakt podatke|Update personal and contact details
            Kontakt podaci|Contact details
            Ime|First name
            Prezime|Last name
            Odustani|Cancel
            Sačuvaj promjene|Save changes
            Unesite ime|Enter first name
            Unesite prezime|Enter last name
            E-mail adresa|Email address
            Broj telefona|Phone number
            Odaberi profilnu sliku|Choose profile picture
            Odaberi banner|Choose banner
            Sliku nije moguće otvoriti.|The image could not be opened.
            """);

    private ProfileLanguage() {}

    static String text(String original, boolean english) {
        return english ? ENGLISH.getOrDefault(original, original) : original;
    }

    static boolean hasTranslation(String original) {
        return ENGLISH.containsKey(original);
    }

    private static Map<String, String> translations(String lines) {
        Map<String, String> result = new HashMap<>();
        for (String line : lines.split("\n")) {
            String[] pair = line.split("\\|", 2);
            if (pair.length == 2) result.put(pair[0], pair[1]);
        }
        return result;
    }
}
