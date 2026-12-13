package de.logoapp.ui

/** The texts behind the „?“ buttons of the parent area. */
internal object HelpTexts {
    const val PARENT_AREA = """
Im Elternbereich stellst du die App für dein Kind ein. Kinder kommen nicht hierher: Das Zahnrad auf dem Startbildschirm muss dafür 3 Sekunden gedrückt werden.

„Allgemein“: Stimme, Sprechtempo, wie bei „Was ist das?“ bewertet wird, Rundenzahl und Darstellung.

„Spiele“: welche Spiele auf dem Startbildschirm erscheinen, in welcher Reihenfolge, und mit welchen Wörtern jedes Spiel spielt.

„Bilder & Wörter“: Bilder durch eigene Fotos ersetzen, Wörter umbenennen, neue Wörter anlegen – und mitgelieferte Bilder und Namen jederzeit wiederherstellen.

„Ansagen“: was die App sagt, z. B. die Begrüßung, das Lob oder die Aufgaben. Jede Ansage kann geändert oder ausgeschaltet werden.

„Fortschritt“: was dein Kind schon geübt hat und welche Wörter noch schwerfallen.

Alles wird sofort gespeichert und bleibt auf diesem Tablet. „Fertig“ führt zurück zum Startbildschirm.
"""

    const val SPEECH = """
Die App spricht mit der Sprachausgabe von Android (meist „Sprachausgabe von Google“). Dafür muss eine deutsche Stimme installiert sein.

Sprechtempo: Für kleine Kinder ist etwas langsamer als normal meist besser. Mit „Probe hören“ kannst du es gleich ausprobieren.

„Stimme installieren“ öffnet die Android-Seite zum Herunterladen deutscher Stimmen. Unter „Einstellungen“ kannst du die Sprachausgabe von Android selbst einstellen, z. B. eine andere Stimme wählen.

Was die App in den Spielen sagt, stellst du im Reiter „Ansagen“ ein.
"""

    const val LISTENING = """
Bei „Was ist das?“ benennt dein Kind ein Bild. Wer entscheidet, ob es richtig war?

Automatisch: Die App hört mit dem Mikrofon zu und entscheidet selbst. Die Spracherkennung läuft nur auf dem Tablet, nichts wird aufgenommen oder verschickt. Sie hört nur auf die Wörter des Spiels und ihre Wortpaare (z. B. „Tanne“ statt „Kanne“) und sagt dann, was sie gehört hat. Weil sie für Erwachsenenstimmen gemacht ist, irrt sie sich bei Kindern manchmal – dann kannst du mit „Begleitperson“ besser fahren.

Begleitperson: Du hörst zu und tippst auf ✓ (richtig) oder ↻ (noch einmal). Nach zwei Versuchen sagt die App das Wort vor, und dein Kind spricht es nach.

Nur üben: Ohne Bewertung. Du tippst ✓, wenn ihr weitermachen möchtet. Diese Runden zählen nicht für „Schwierige Wörter öfter üben“.

Mit „Mikrofon testen“ siehst du, was die Spracherkennung versteht.
"""

    const val ROUNDS = """
So viele Bilder kommen in einer Übung bei „Hör genau!“, „Was ist das?“ und „Silben-Trommel“ dran. Danach gibt es eine kleine Feier mit den gesammelten Sternen.

Für jüngere Kinder oder an müden Tagen sind 4 Runden oft genug. „Bildertafel“ und „Bilder-Kino“ haben keine Runden: Dein Kind tippt, so lange es mag.
"""

    const val PRACTICE = """
Die App merkt sich, welche Wörter dein Kind beim ersten Versuch richtig hatte.

Eingeschaltet kommen Wörter, die zuletzt schwerfielen, öfter dran – aber höchstens in jeder zweiten Runde und nie gleich am Anfang, damit dein Kind viele Erfolge erlebt. Wörter, die schon sicher sitzen, kommen seltener.

Ausgeschaltet kommen alle Wörter der Liste gleich oft dran, in zufälliger Reihenfolge.
"""

    const val DISPLAY = """
Wörter unter den Bildern: Auf dem Startbildschirm, in „Bildertafel“ und im „Bilder-Kino“ kann unter jedem Bild sein Name stehen. Für Kinder, die noch nicht lesen, sind Bilder allein oft übersichtlicher; für dich als Begleitperson kann die Schrift hilfreich sein.

In den Übungsspielen steht nie ein Wort unter dem Bild, damit dein Kind wirklich hinhören bzw. benennen muss.
"""

    const val GAMES = """
Jede Karte steht für ein Spiel.

„Auf dem Startbildschirm zeigen“: Ausgeschaltete Spiele sieht dein Kind nicht. So kannst du z. B. nur die Spiele anbieten, die gerade zu euren Übungen passen.

„▲ nach vorne“ / „▼ nach hinten“ ändert die Reihenfolge auf dem Startbildschirm.

„Wörter auswählen“ legt fest, mit welchen Bildern das Spiel spielt. Bei „Hör genau!“ sind es Wortpaare (z. B. Kanne – Tanne), weil dein Kind zwischen zwei ähnlich klingenden Wörtern wählt.

„Bildertafel“ hat stattdessen mehrere Tafeln, jede mit eigenem Namen, Bild und eigenen Wörtern.

Manche Spiele haben eigene Einstellungen, z. B. die Videos im „Bilder-Kino“.
"""

    const val WORD_LIST = """
Hier wählst du die Bilder (bzw. Wortpaare) für dieses Spiel.

Antippen nimmt ein Bild dazu oder wieder heraus. Die gewählten Bilder stehen oben, in der Reihenfolge, in der sie im Spiel erscheinen (bei „Bilder-Kino“) bzw. aus der die App auswählt.

Reihenfolge ändern: Ein gewähltes Bild lange gedrückt halten und an die neue Stelle ziehen.

„Vorlage“ übernimmt eine fertige Auswahl, z. B. alle Wörter mit K und T. „Alle“ und „Keine“ wählen alles bzw. nichts aus.

„+ Neues Wort mit Foto“ legt ein eigenes Wort an (z. B. „Oma“ oder das Kuscheltier) und nimmt es gleich in die Liste auf.

Ein Spiel ohne Wörter erscheint nicht auf dem Startbildschirm.
"""

    const val PAIRS = """
Ein Wortpaar sind zwei Wörter, die sich nur in einem Laut unterscheiden, z. B. „Kanne“ und „Tanne“ (k – t).

„Hör genau!“ zeigt in jeder Runde die zwei Bilder eines Paars, nennt eines davon, und dein Kind tippt das richtige an.

Bei „Was ist das?“ helfen die Paare der Spracherkennung: Sagt dein Kind „Tanne“ statt „Kanne“, erkennt die App die Verwechslung und sagt das Wort noch einmal deutlich vor.

Neues Wortpaar: Zwei Bilder wählen (auch eigene Wörter mit Foto) und optional die Laute angeben, um die es geht. Mitgelieferte Paare, die du entfernst, lassen sich jederzeit wiederherstellen.
"""

    const val BOARDS = """
„Bildertafel“ hat mehrere Tafeln, z. B. eine zum Essen, eine mit Spielsachen. Dein Kind wählt zuerst eine Tafel, dann tippt es auf ein Bild, und die App sagt das Wort. So kann es zeigen, was es möchte, oder einfach Wörter hören.

Jede Tafel hat einen Namen (den sagt die App beim Öffnen), ein Bild für die Übersicht und eigene Wörter.

„Bearbeiten“ ändert Name, Bild und Wörter. „▲/▼“ ändert die Reihenfolge in der Übersicht. „Löschen“ entfernt nur die Tafel; ihre Bilder und Wörter bleiben erhalten.

„Vorlage hinzufügen“ holt eine mitgelieferte Tafel zurück, z. B. nachdem du sie gelöscht hast.

Gibt es nur eine Tafel, öffnet das Spiel sie gleich, ohne Übersicht.
"""

    const val BOARD_EDITOR = """
Name: So heißt die Tafel; die App sagt den Namen, wenn dein Kind die Tafel öffnet.

„Bild der Tafel ändern“: Dieses Bild steht in der Übersicht für die Tafel. Ohne eigene Wahl nimmt die App das erste Bild der Tafel.

Bilder: Antippen nimmt ein Bild dazu oder heraus. Gewählte Bilder lange gedrückt halten und ziehen, um die Reihenfolge auf der Tafel zu ändern.

„+ Neues Wort mit Foto“ legt ein eigenes Wort an (z. B. das Lieblingsessen) und setzt es gleich auf diese Tafel.
"""

    const val PICTURES = """
Hier siehst du alle Bilder und Wörter der App.

Antippen öffnet ein Bild: Dort kannst du ein eigenes Foto aufnehmen oder vom Tablet wählen, das Wort umbenennen (z. B. „Mama“ statt „Mutter“), den Artikel und die Silben ändern und festlegen, in welchen Spielen das Wort vorkommt.

„+ Neues Wort mit Foto“ legt ein ganz eigenes Wort mit Foto an, z. B. „Oma“, „Kita“ oder den Namen des Haustiers.

Mitgelieferte Bilder gehen nicht verloren: Geänderte Bilder tragen „↺ Original“. Damit holst du das ausgelieferte Bild und den ausgelieferten Namen zurück. In der Bearbeitung kannst du auch nur das Bild oder nur den Namen zurückholen. „Alle Originale wiederherstellen“ macht das für alle mitgelieferten Wörter auf einmal; eigene Wörter bleiben dabei erhalten.

Fotos bleiben auf diesem Tablet.
"""

    const val ITEM_EDITOR = """
Bild: „Foto aufnehmen“ oder „Bild vom Tablet wählen“. Danach wählst du den Ausschnitt (verschieben mit einem Finger, vergrößern mit zwei).

Wort: So spricht die App es aus. Mit „Anhören“ prüfst du die Aussprache. Klingt sie falsch, hilft oft eine andere Schreibweise (z. B. mit Bindestrich).

Artikel: Den braucht die App für Sätze wie „Das ist die Kanne.“

Silben: Für die „Silben-Trommel“, mit Bindestrichen getrennt, z. B. „Ba-na-ne“.

„Verwenden in“: In welchen Spielen und auf welchen Bildertafeln das Wort vorkommt.

Bei mitgelieferten Wörtern siehst du unten das Original und kannst Bild und/oder Namen jederzeit wiederherstellen.
"""

    const val PHRASES = """
Hier legst du fest, was die App sagt: die Begrüßung, die Aufgaben in den Spielen, das Lob und die Mutmacher und was am Ende einer Übung kommt.

Schalter: Ausgeschaltete Ansagen sagt die App gar nicht. Das ist z. B. praktisch, wenn du die Aufgaben lieber selbst stellst. Die Wörter selbst (z. B. „Kanne“) sagt die App immer.

Text: Eine Zeile ist eine Ansage. Schreibst du mehrere Zeilen, sucht die App jedes Mal zufällig eine davon aus – so klingt sie abwechslungsreicher.

Platzhalter in eckigen Klammern werden beim Sprechen ersetzt, z. B. [Wort] durch „Kanne“ oder [Wort mit Artikel] durch „die Kanne“. Welche Platzhalter eine Ansage kennt, steht unter dem Textfeld.

[Lob] und [Mutmacher] stehen für eine Ansage aus „Lob und Mut“. Änderst du dort das Lob, ändert es sich in allen Spielen.

„▶ Anhören“ spricht die Ansage mit Beispielwörtern. „Zurücksetzen“ stellt den ausgelieferten Text wieder her.
"""

    const val PROGRESS = """
Hier siehst du, was dein Kind geübt hat: wie oft jedes Spiel gespielt wurde und wie viele Wörter beim ersten Versuch richtig waren.

„Fällt noch schwer“ nennt die Wörter, die am seltensten beim ersten Versuch klappten – gut für eure nächsten Übungen. Mit „Schwierige Wörter öfter üben“ (unter „Allgemein“) kommen sie in den Spielen öfter dran.

Gezählt werden nur zu Ende gespielte Übungen. Alles bleibt auf diesem Tablet. „Fortschritt löschen“ setzt auch die Sterne zurück.
"""
}
