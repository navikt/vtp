package no.nav.foreldrepenger.vtp.server.auth.rest;

/**
 * Felles HTML-ramme for innloggingssidene i VTP (Azure AD og ID-porten).
 */
public final class LoginSideHtml {

    private static final String CSS = """
            body { font-family: system-ui, -apple-system, "Segoe UI", Roboto, sans-serif; margin: 0; background: #f3f4f6; color: #1f2937; }
            main { max-width: 960px; margin: 0 auto; padding: 24px; }
            main.bred { max-width: 1600px; }
            .rutenett { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 12px; }
            .rutenett .kort { margin-bottom: 0; }
            a.kort.klikkbar { display: block; color: inherit; text-decoration: none; cursor: pointer; transition: border-color .15s, box-shadow .15s; }
            a.kort.klikkbar h2 { color: #0056b4; }
            a.kort.klikkbar:hover, a.kort.klikkbar:focus-visible { border-color: #0056b4; box-shadow: 0 0 0 2px #0056b4; outline: none; }
            a.kort.klikkbar:hover h2 { text-decoration: underline; }
            .kort ul.beskrivelser { margin: 8px 0 0; padding-left: 18px; }
            h1 { font-size: 1.6rem; margin: 0 0 4px; }
            p.ingress { margin: 0 0 20px; color: #4b5563; }
            .kort { background: #fff; border: 1px solid #d1d5db; border-radius: 8px; padding: 14px 18px; margin-bottom: 12px; }
            .kort h2 { font-size: 1.15rem; margin: 0 0 4px; }
            .kort a.logginn { color: #0056b4; text-decoration: none; }
            .kort a.logginn:hover { text-decoration: underline; }
            .meta { color: #4b5563; font-size: 0.9rem; margin-bottom: 6px; }
            .merkelapper { display: flex; flex-wrap: wrap; gap: 6px; margin: 6px 0 0; padding: 0; list-style: none; }
            .merkelapp { background: #e0ecfb; color: #0b3c73; border-radius: 12px; padding: 2px 10px; font-size: 0.85rem; }
            .merkelapp.advarsel { background: #fde8e8; color: #8a1c1c; }
            .merkelapp.noytral { background: #eceff3; color: #374151; }
            .person { padding: 8px 0; border-top: 1px solid #eceff3; }
            .person:first-of-type { border-top: none; }
            .tom { background: #fff8e1; border: 1px solid #f5d37a; border-radius: 8px; padding: 14px 18px; }
            form.manuell { background: #fff; border: 1px dashed #9ca3af; border-radius: 8px; padding: 14px 18px; margin-bottom: 20px; }
            form.manuell input[type=text] { padding: 6px 8px; font-size: 1rem; width: 16ch; }
            form.manuell input[type=submit] { padding: 6px 12px; font-size: 1rem; }
            code { background: #eceff3; padding: 1px 4px; border-radius: 4px; }
            """;

    private LoginSideHtml() {
    }

    public static String side(String tittel, String innhold) {
        return side(tittel, innhold, false);
    }

    public static String side(String tittel, String innhold, boolean bred) {
        return """
                <!DOCTYPE html>
                <html lang="no">
                <head>
                <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>%s</title>
                <style>%s</style>
                </head>
                <body>
                <main%s>
                %s
                </main>
                </body>
                </html>
                """.formatted(escape(tittel), CSS, bred ? " class=\"bred\"" : "", innhold);
    }

    public static String escape(Object verdi) {
        if (verdi == null) {
            return "";
        }
        var tekst = verdi.toString();
        var sb = new StringBuilder(tekst.length());
        for (var c : tekst.toCharArray()) {
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }
}
