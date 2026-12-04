package no.nav.foreldrepenger.vtp.server.auth.rest;

/**
 * Felles HTML-ramme for innloggingssidene i VTP (Azure AD og ID-porten).
 */
public final class LoginSideHtml {

    /*
     * Etterligner Aksel (Navs designsystem) uten å dra inn avhengigheter.
     * Tokenverdier kopiert fra @navikt/ds-css 8.23.2 (lyst tema). Komponentstil etter LinkCard, Tag, TextField og Button.
     */
    private static final String CSS = """
            @font-face { font-family: "Source Sans 3"; font-style: normal; font-weight: 400 650; font-display: swap;
              src: url(https://cdn.nav.no/aksel/fonts/SourceSans3-normal.woff2) format("woff2"); }
            :root {
              --ax-neutral-000: #fff; --ax-neutral-100: #f5f6f7; --ax-neutral-200: #ecedef; --ax-neutral-400A: rgba(0, 22, 48, .19);
              --ax-neutral-600: #6f7785; --ax-neutral-900: #49515e; --ax-neutral-1000: #202733;
              --ax-accent-200: #e4eeff; --ax-accent-600: #2176d4; --ax-accent-700: #0063c1; --ax-accent-800: #005bb6; --ax-accent-1000: #002459;
              --ax-info-200: #e3eff7; --ax-info-1000: #002942;
              --ax-danger-200: #ffe8f0; --ax-danger-1000: #560000;
              --ax-warning-200: #ffebc7; --ax-warning-400: #ffcb6f; --ax-warning-1000: #481700;
              --ax-bg-default: var(--ax-neutral-100); --ax-bg-raised: var(--ax-neutral-000);
              --ax-text-default: var(--ax-neutral-1000); --ax-text-subtle: var(--ax-neutral-900); --ax-text-link: var(--ax-accent-800);
              --ax-border-subtleA: var(--ax-neutral-400A); --ax-border-default: var(--ax-neutral-600); --ax-border-focus: var(--ax-neutral-1000);
              --ax-radius-4: 4px; --ax-radius-8: 8px; --ax-radius-12: 12px;
              --ax-space-4: .25rem; --ax-space-8: .5rem; --ax-space-12: .75rem; --ax-space-16: 1rem; --ax-space-20: 1.25rem;
              --ax-space-24: 1.5rem; --ax-space-32: 2rem;
              --ax-font-family: "Source Sans 3", "Source Sans Pro", Arial, sans-serif;
            }
            * { box-sizing: border-box; }
            body { font-family: var(--ax-font-family); font-size: 1rem; line-height: 1.5; margin: 0;
                   background: var(--ax-bg-default); color: var(--ax-text-default); -webkit-font-smoothing: antialiased; }
            main { max-width: 960px; margin: 0 auto; padding: var(--ax-space-32) var(--ax-space-24); }
            main.bred { max-width: 1600px; }
            h1 { font-size: 1.75rem; line-height: 2.25rem; font-weight: 600; margin: 0 0 var(--ax-space-8); }
            h2 { font-size: 1.25rem; line-height: 1.75rem; font-weight: 600; margin: 0 0 var(--ax-space-4); }
            p.ingress { font-size: 1.125rem; margin: 0 0 var(--ax-space-24); color: var(--ax-text-subtle); }
            a { color: var(--ax-text-link); text-underline-offset: .1em; }
            a:hover { text-decoration-thickness: 2px; }
            a:focus-visible { outline: 3px solid var(--ax-border-focus); outline-offset: 3px; border-radius: var(--ax-radius-4); }
            code { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: .875rem;
                   background: var(--ax-neutral-200); padding: 0 var(--ax-space-4); border-radius: var(--ax-radius-4); }

            .rutenett { display: grid; grid-template-columns: repeat(auto-fill, minmax(320px, 1fr)); gap: var(--ax-space-16); }
            .kort { background: var(--ax-bg-raised); border: 1px solid var(--ax-border-subtleA); border-radius: var(--ax-radius-12);
                    padding: var(--ax-space-16) var(--ax-space-20); margin-bottom: var(--ax-space-16); }
            .rutenett .kort { margin-bottom: 0; }
            a.kort.klikkbar { display: block; color: var(--ax-text-default); text-decoration: none; cursor: pointer;
                              transition: border-color .3s cubic-bezier(0, 0, 0, 1), box-shadow .3s cubic-bezier(0, 0, 0, 1); }
            a.kort.klikkbar h2 { color: var(--ax-text-default); }
            a.kort.klikkbar:hover { border-color: var(--ax-border-default); box-shadow: 0 0 0 1px var(--ax-border-default); }
            a.kort.klikkbar:hover h2 { text-decoration: underline; }
            a.kort.klikkbar:focus-visible { outline: 3px solid var(--ax-border-focus); outline-offset: 3px; border-radius: var(--ax-radius-12); }
            .kort a.logginn { font-weight: 600; }

            .meta { color: var(--ax-text-subtle); font-size: .875rem; margin-bottom: var(--ax-space-8); }
            .kort ul.beskrivelser { margin: var(--ax-space-12) 0 0; padding-left: var(--ax-space-20); }
            .person { padding: var(--ax-space-12) 0; border-top: 1px solid var(--ax-border-subtleA); }
            .person:first-child { border-top: none; padding-top: 0; }

            .merkelapper { display: flex; flex-wrap: wrap; gap: var(--ax-space-8); margin: var(--ax-space-8) 0 0; padding: 0; list-style: none; }
            .merkelapp { display: inline-flex; align-items: center; min-height: 1.5rem; padding: 0 var(--ax-space-8);
                         border-radius: var(--ax-radius-4); font-size: .875rem; line-height: 1;
                         background: var(--ax-info-200); color: var(--ax-info-1000); }
            .merkelapp.advarsel { background: var(--ax-danger-200); color: var(--ax-danger-1000); }
            .merkelapp.noytral { background: var(--ax-neutral-200); color: var(--ax-text-default); }

            .tom { background: var(--ax-warning-200); border: 1px solid var(--ax-warning-400); color: var(--ax-warning-1000);
                   border-radius: var(--ax-radius-12); padding: var(--ax-space-16) var(--ax-space-20); }

            form.manuell { display: flex; flex-wrap: wrap; align-items: flex-end; gap: var(--ax-space-12);
                           background: var(--ax-bg-raised); border: 1px solid var(--ax-border-subtleA); border-radius: var(--ax-radius-12);
                           padding: var(--ax-space-16) var(--ax-space-20); margin-bottom: var(--ax-space-24); }
            form.manuell label { width: 100%; font-weight: 600; }
            form.manuell input[type=text] { font: inherit; min-height: 3rem; padding: 0 var(--ax-space-12); width: 16ch;
                                            border: 1px solid var(--ax-border-default); border-radius: var(--ax-radius-8);
                                            background: var(--ax-bg-raised); color: var(--ax-text-default); }
            form.manuell input[type=text]:hover { border-color: var(--ax-accent-600); }
            form.manuell input[type=text]:focus-visible { outline: 3px solid var(--ax-border-focus); outline-offset: 1px; }
            form.manuell input[type=submit] { font: inherit; font-weight: 600; min-height: 3rem; padding: 0 var(--ax-space-20);
                                              border: none; border-radius: var(--ax-radius-8); cursor: pointer;
                                              background: var(--ax-accent-600); color: var(--ax-neutral-000); }
            form.manuell input[type=submit]:hover { background: var(--ax-accent-700); }
            form.manuell input[type=submit]:focus-visible { outline: 3px solid var(--ax-border-focus); outline-offset: 3px; }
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
