package org.example.tp3;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@WebServlet(name = "contactServlet", value = "/contacts")
public class ContactServlet extends HttpServlet {
    private static final String CONTACTS_ATTRIBUTE = "contacts";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");
        if ("ajouter".equals(action)) {
            afficherFormulaire(response, request, "", null);
        } else if ("supprimer".equals(action)) {
            supprimerContact(request, response);
        } else {
            afficherListe(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        String nom = valeur(request, "nom");
        String prenom = valeur(request, "prenom");
        String telephone = valeur(request, "telephone");
        String email = valeur(request, "email");

        if ("ajouter".equals(request.getParameter("action"))
                && !nom.isEmpty() && !prenom.isEmpty() && !telephone.isEmpty() && !email.isEmpty()) {
            List<Contact> contacts = contacts(request.getSession());
            synchronized (contacts) {
                contacts.add(new Contact(nom, prenom, telephone, email));
            }
            response.sendRedirect(request.getContextPath() + "/contacts?action=liste");
            return;
        }

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        afficherFormulaire(response, request, "Tous les champs sont obligatoires.", new String[]{
                nom, prenom, telephone, email
        });
    }

    private void afficherListe(HttpServletRequest request, HttpServletResponse response) throws IOException {
        List<Contact> contacts = contacts(request.getSession());
        String recherche = valeur(request, "q");
        String rechercheMinuscule = recherche.toLowerCase(Locale.ROOT);
        int nombreContacts = compterContacts(contacts);

        preparerReponse(response);
        PrintWriter out = response.getWriter();
        debutPage(out, "Liste des contacts");
        out.println("<main class=\"page-shell\">");
        out.println("<header class=\"topbar\"><a class=\"brand\" href=\"" + request.getContextPath()
                + "/contacts?action=liste\"><span class=\"brand-mark\" aria-hidden=\"true\">C</span><span>carnet<span class=\"brand-dot\">.</span></span></a><span class=\"topbar-note\">Votre carnet, tout simplement</span></header>");
        out.println("<section class=\"page-heading\"><div><p class=\"eyebrow\">ESPACE PERSONNEL</p><h1>Mes contacts</h1><p class=\"subtitle\">Retrouvez et gérez facilement les personnes qui comptent.</p></div>");
        out.println("<a class=\"button button-primary\" href=\"" + request.getContextPath()
                + "/contacts?action=ajouter\"><span aria-hidden=\"true\">＋</span> Ajouter un contact</a></section>");
        out.println("<section class=\"contacts-card\" aria-label=\"Liste des contacts\">");
        out.println("<div class=\"card-toolbar\"><div><h2>Mon carnet</h2><p class=\"count\">"
                + nombreContacts + (nombreContacts == 1 ? " contact" : " contacts")
                + "</p></div>");
        out.println("<form class=\"search\" method=\"get\" action=\"" + request.getContextPath() + "/contacts\">");
        out.println("<input type=\"hidden\" name=\"action\" value=\"liste\">");
        out.println("<label class=\"visually-hidden\" for=\"q\">Rechercher un contact par nom ou prénom</label>");
        out.println("<span class=\"search-icon\" aria-hidden=\"true\">⌕</span><input id=\"q\" name=\"q\" type=\"search\" value=\""
                + echapper(recherche) + "\" placeholder=\"Rechercher un contact…\">");
        out.println("<button class=\"button button-search\" type=\"submit\">Rechercher</button>");
        if (!recherche.isEmpty()) {
            out.println("<a class=\"clear-search\" href=\"" + request.getContextPath()
                    + "/contacts?action=liste\">Effacer</a>");
        }
        out.println("</form></div>");
        out.println("<div class=\"table-scroll\"><table><thead><tr><th scope=\"col\">Nom</th><th scope=\"col\">Prénom</th><th scope=\"col\">Téléphone</th><th scope=\"col\">Email</th><th scope=\"col\"><span class=\"visually-hidden\">Actions</span></th></tr></thead><tbody>");

        boolean trouve = false;
        synchronized (contacts) {
            for (int i = 0; i < contacts.size(); i++) {
                Contact contact = contacts.get(i);
                String nom = contact.getNom() == null ? "" : contact.getNom();
                String prenom = contact.getPrenom() == null ? "" : contact.getPrenom();
                if (!rechercheMinuscule.isEmpty()
                        && !nom.toLowerCase(Locale.ROOT).contains(rechercheMinuscule)
                        && !prenom.toLowerCase(Locale.ROOT).contains(rechercheMinuscule)) {
                    continue;
                }
                trouve = true;
                out.println("<tr><td class=\"name-cell\">" + echapper(nom) + "</td><td>" + echapper(prenom)
                        + "</td><td class=\"muted-cell\">" + echapper(contact.getTelephone()) + "</td><td>"
                        + echapper(contact.getEmail()) + "</td><td class=\"actions-cell\"><a class=\"delete-link\" href=\""
                        + request.getContextPath() + "/contacts?action=supprimer&amp;id=" + i
                        + "\" aria-label=\"Supprimer " + echapper(prenom) + " " + echapper(nom)
                        + "\" onclick=\"return confirm('Supprimer ce contact ?')\"><span aria-hidden=\"true\">×</span> Supprimer</a></td></tr>");
            }
        }
        if (!trouve) {
            out.println("<tr><td colspan=\"5\"><div class=\"empty-state\"><span class=\"empty-icon\" aria-hidden=\"true\">♡</span><strong>"
                    + (recherche.isEmpty() ? "Votre carnet est encore vide" : "Aucun résultat")
                    + "</strong><span>" + (recherche.isEmpty()
                    ? "Ajoutez votre premier contact pour le retrouver ici."
                    : "Essayez avec un autre nom ou prénom.")
                    + "</span>" + (recherche.isEmpty() ? "<a href=\"" + request.getContextPath()
                    + "/contacts?action=ajouter\">Ajouter un contact</a>" : "") + "</div></td></tr>");
        }
        out.println("</tbody></table></div></section><footer class=\"page-footer\">Vos contacts restent privés et sont conservés pendant votre session.</footer></main>");
        finPage(out);
    }

    private void afficherFormulaire(HttpServletResponse response, HttpServletRequest request,
                                    String erreur, String[] valeurs) throws IOException {
        preparerReponse(response);
        PrintWriter out = response.getWriter();
        debutPage(out, "Ajouter un contact");
        out.println("<main class=\"page-shell\">");
        out.println("<header class=\"topbar\"><a class=\"brand\" href=\"" + request.getContextPath()
                + "/contacts?action=liste\"><span class=\"brand-mark\" aria-hidden=\"true\">C</span><span>carnet<span class=\"brand-dot\">.</span></span></a><span class=\"topbar-note\">Votre carnet, tout simplement</span></header>");
        out.println("<section class=\"form-layout\"><div class=\"form-intro\"><a class=\"back-link\" href=\""
                + request.getContextPath() + "/contacts?action=liste\"><span aria-hidden=\"true\">←</span> Retour aux contacts</a>");
        out.println("<p class=\"eyebrow\">NOUVEAU CONTACT</p><h1>Une nouvelle rencontre.</h1><p class=\"subtitle\">Gardez ses coordonnées à portée de main.</p></div>");
        out.println("<div class=\"form-card\"><div class=\"form-card-heading\"><span class=\"form-icon\" aria-hidden=\"true\">＋</span><div><h2>Ses coordonnées</h2><p>Tous les champs sont obligatoires.</p></div></div>");
        if (!erreur.isEmpty()) {
            out.println("<p class=\"error\" role=\"alert\"><span aria-hidden=\"true\">!</span> " + echapper(erreur) + "</p>");
        }
        String[] champs = {"nom", "prenom", "telephone", "email"};
        String[] libelles = {"Nom", "Prénom", "Téléphone", "Email"};
        String[] types = {"text", "text", "tel", "email"};
        String[] placeholders = {"Ex. Diop", "Ex. Aïssatou", "Ex. 06 12 34 56 78", "Ex. prenom@exemple.fr"};
        out.println("<form class=\"contact-form\" method=\"post\" action=\"" + request.getContextPath()
                + "/contacts?action=ajouter\">");
        for (int i = 0; i < champs.length; i++) {
            String valeur = valeurs == null ? "" : valeurs[i];
            out.println("<label for=\"" + champs[i] + "\">" + libelles[i] + "<span aria-hidden=\"true\">*</span></label>");
            out.println("<input id=\"" + champs[i] + "\" name=\"" + champs[i] + "\" type=\""
                    + types[i] + "\" value=\"" + echapper(valeur) + "\" placeholder=\""
                    + placeholders[i] + "\" autocomplete=\"" + (i == 0 ? "family-name"
                    : i == 1 ? "given-name" : i == 2 ? "tel" : "email")
                    + "\" required>");
        }
        out.println("<div class=\"form-actions\"><a class=\"button button-secondary\" href=\""
                + request.getContextPath() + "/contacts?action=liste\">Annuler</a><button class=\"button button-primary\" type=\"submit\">Enregistrer le contact <span aria-hidden=\"true\">→</span></button></div></form></div></section>");
        out.println("<footer class=\"page-footer\">Les champs marqués d’un * sont nécessaires pour enregistrer le contact.</footer></main>");
        finPage(out);
    }

    private void supprimerContact(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String id = request.getParameter("id");
        if (id == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "L'identifiant du contact est obligatoire.");
            return;
        }

        int index;
        try {
            index = Integer.parseInt(id);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "L'identifiant du contact est invalide.");
            return;
        }

        List<Contact> contacts = contacts(request.getSession());
        synchronized (contacts) {
            if (index < 0 || index >= contacts.size()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Contact introuvable.");
                return;
            }
            contacts.remove(index);
        }
        response.sendRedirect(request.getContextPath() + "/contacts?action=liste");
    }

    @SuppressWarnings("unchecked")
    private List<Contact> contacts(HttpSession session) {
        Object valeur = session.getAttribute(CONTACTS_ATTRIBUTE);
        if (valeur == null) {
            List<Contact> contacts = new ArrayList<>();
            session.setAttribute(CONTACTS_ATTRIBUTE, contacts);
            return contacts;
        }
        return (List<Contact>) valeur;
    }

    private String valeur(HttpServletRequest request, String parametre) {
        String valeur = request.getParameter(parametre);
        return valeur == null ? "" : valeur.trim();
    }

    private int compterContacts(List<Contact> contacts) {
        synchronized (contacts) {
            return contacts.size();
        }
    }

    private void preparerReponse(HttpServletResponse response) {
        response.setContentType("text/html; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
    }

    private void debutPage(PrintWriter out, String titre) {
        out.println("<!DOCTYPE html><html lang=\"fr\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">");
        out.println("<meta name=\"theme-color\" content=\"#f6f7f4\"><title>" + echapper(titre) + " · Carnet</title><style>");
        out.println(":root{color-scheme:light;--ink:#203b3a;--muted:#758582;--teal:#26766d;--teal-dark:#1d625b;--mint:#e7f2ee;--paper:#fff;--line:#e7ece8;--canvas:#f6f7f4;--coral:#b85f50;--shadow:0 16px 48px rgba(32,59,58,.07)}");
        out.println("*{box-sizing:border-box}body{margin:0;background:var(--canvas);color:var(--ink);font:15px/1.55 -apple-system,BlinkMacSystemFont,\"Segoe UI\",sans-serif;-webkit-font-smoothing:antialiased}a{color:inherit}.page-shell{width:min(1080px,calc(100% - 48px));margin:0 auto}.topbar{height:82px;display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid rgba(32,59,58,.08)}");
        out.println(".brand{display:inline-flex;align-items:center;gap:10px;text-decoration:none;font-size:21px;font-weight:750;letter-spacing:-.7px}.brand-mark{display:grid;place-items:center;width:34px;height:34px;border-radius:11px;background:var(--teal);color:white;font-size:17px;font-weight:700;box-shadow:0 5px 12px rgba(38,118,109,.2)}.brand-dot{color:#d7956e}.topbar-note{color:var(--muted);font-size:13px}.page-heading{display:flex;align-items:flex-end;justify-content:space-between;gap:24px;padding:54px 0 30px}.eyebrow{margin:0 0 8px;color:var(--teal);font-size:11px;font-weight:750;letter-spacing:1.55px}.page-heading h1,.form-intro h1{margin:0;font-size:clamp(32px,5vw,43px);line-height:1.12;letter-spacing:-1.6px}.subtitle{margin:10px 0 0;color:var(--muted);font-size:15px}");
        out.println(".button{min-height:44px;display:inline-flex;align-items:center;justify-content:center;gap:9px;padding:0 17px;border:1px solid transparent;border-radius:9px;text-decoration:none;font:inherit;font-weight:650;cursor:pointer;transition:background .16s ease,transform .16s ease,box-shadow .16s ease}.button:hover{transform:translateY(-1px)}.button:focus-visible,a:focus-visible,input:focus-visible{outline:3px solid rgba(38,118,109,.28);outline-offset:3px}.button-primary{background:var(--teal);color:#fff;box-shadow:0 5px 13px rgba(38,118,109,.16)}.button-primary:hover{background:var(--teal-dark);box-shadow:0 7px 17px rgba(38,118,109,.21)}.button-primary>span{font-size:19px;line-height:1}.contacts-card,.form-card{background:var(--paper);border:1px solid rgba(32,59,58,.055);border-radius:16px;box-shadow:var(--shadow)}.contacts-card{overflow:hidden}.card-toolbar{display:flex;align-items:center;justify-content:space-between;gap:20px;padding:23px 26px;border-bottom:1px solid var(--line)}.card-toolbar h2,.form-card h2{margin:0;font-size:17px;letter-spacing:-.3px}.count{margin:3px 0 0;color:var(--muted);font-size:13px}");
        out.println(".search{position:relative;display:flex;align-items:center;gap:8px;margin:0}.search-icon{position:absolute;left:13px;color:#8a9995;font-size:23px;line-height:1;pointer-events:none;transform:rotate(-20deg)}.search input{width:min(260px,28vw);height:42px;padding:0 12px 0 39px;border:1px solid var(--line);border-radius:8px;background:#fbfcfa;color:var(--ink);font:inherit;font-size:13px;transition:border-color .15s,box-shadow .15s}.search input:focus,.contact-form input:focus{border-color:var(--teal);box-shadow:0 0 0 3px rgba(38,118,109,.1);outline:none}.search input::placeholder,.contact-form input::placeholder{color:#a1ada9}.button-search{min-height:42px;padding:0 14px;font-size:13px}.clear-search{color:var(--muted);font-size:13px;text-decoration:none;padding:7px}.clear-search:hover{color:var(--teal);text-decoration:underline}");
        out.println(".table-scroll{overflow-x:auto}table{width:100%;border-collapse:collapse;text-align:left}th{height:49px;padding:0 20px;background:#fbfcfa;color:#84918e;font-size:10px;font-weight:750;letter-spacing:1px;text-transform:uppercase;white-space:nowrap}th:first-child,td:first-child{padding-left:26px}td{height:63px;padding:10px 20px;border-top:1px solid #eff2ef;color:#536460;font-size:13px;white-space:nowrap}tbody tr{transition:background .14s}tbody tr:hover{background:#fbfdfb}.name-cell{color:var(--ink);font-weight:650}.muted-cell{color:#657571}.actions-cell{text-align:right}.delete-link{display:inline-flex;align-items:center;gap:3px;padding:6px 8px;border-radius:6px;color:#9a7771;font-size:12px;text-decoration:none;transition:background .15s,color .15s}.delete-link span{font-size:17px;line-height:1}.delete-link:hover{background:#fbefed;color:var(--coral)}.empty-state{min-height:220px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:7px;text-align:center;white-space:normal;color:var(--muted)}.empty-icon{display:grid;place-items:center;width:47px;height:47px;margin-bottom:5px;border-radius:15px;background:var(--mint);color:var(--teal);font-size:23px}.empty-state strong{color:var(--ink);font-size:15px}.empty-state a{margin-top:5px;color:var(--teal);font-size:13px;font-weight:650;text-decoration:none}.empty-state a:hover{text-decoration:underline}.page-footer{padding:20px 4px 38px;color:#95a19d;font-size:12px}");
        out.println(".form-layout{display:grid;grid-template-columns:minmax(0,1fr) minmax(360px,500px);align-items:center;gap:clamp(40px,9vw,120px);max-width:940px;margin:54px auto 30px}.back-link{display:inline-flex;align-items:center;gap:8px;margin-bottom:46px;color:var(--muted);font-size:13px;text-decoration:none}.back-link:hover{color:var(--teal)}.back-link span{font-size:18px}.form-intro h1{font-size:clamp(36px,5vw,50px)}.form-intro .subtitle{max-width:300px;line-height:1.7}.form-card{padding:28px 30px}.form-card-heading{display:flex;align-items:center;gap:13px;padding-bottom:22px;border-bottom:1px solid var(--line)}.form-icon{display:grid;place-items:center;width:42px;height:42px;border-radius:12px;background:var(--mint);color:var(--teal);font-size:23px}.form-card-heading p{margin:3px 0 0;color:var(--muted);font-size:12px}.contact-form{padding-top:7px}.contact-form label{display:block;margin:15px 0 6px;color:#52635e;font-size:12px;font-weight:650}.contact-form label span{margin-left:3px;color:var(--coral)}.contact-form input{width:100%;height:44px;padding:0 12px;border:1px solid #e3e9e5;border-radius:8px;background:#fcfdfb;color:var(--ink);font:inherit;font-size:14px;transition:border-color .15s,box-shadow .15s}.form-actions{display:flex;justify-content:flex-end;gap:10px;margin-top:25px;padding-top:20px;border-top:1px solid var(--line)}.button-secondary{border-color:var(--line);background:#fff;color:#5f706c}.button-secondary:hover{background:#f8faf8}.error{display:flex;align-items:center;gap:9px;margin:17px 0 0;padding:11px 13px;border:1px solid #f1d8d2;border-radius:8px;background:#fff7f5;color:#a1493d;font-size:13px}.error span{display:grid;place-items:center;width:19px;height:19px;border-radius:50%;background:#f5ded9;font-weight:750}");
        out.println(".visually-hidden{position:absolute;width:1px;height:1px;padding:0;margin:-1px;overflow:hidden;clip:rect(0,0,0,0);white-space:nowrap;border:0}@media(max-width:700px){.page-shell{width:min(100% - 32px,560px)}.topbar{height:68px}.topbar-note{font-size:11px}.page-heading{align-items:flex-start;flex-direction:column;padding:38px 0 23px}.page-heading .button{width:100%}.card-toolbar{align-items:stretch;flex-direction:column;padding:20px}.search{width:100%;flex-wrap:wrap}.search input{width:auto;min-width:0;flex:1}.button-search{white-space:nowrap}th,td{padding-right:14px;padding-left:14px}.table-scroll table{min-width:690px}th:first-child,td:first-child{padding-left:20px}.form-layout{grid-template-columns:1fr;gap:22px;margin:32px auto}.back-link{margin-bottom:28px}.form-intro h1 br{display:none}.form-card{padding:23px 20px}.form-actions{justify-content:stretch}.form-actions .button{flex:1;padding:0 10px;font-size:13px}}@media(max-width:390px){.topbar-note{max-width:130px;text-align:right}.search{gap:6px}.clear-search{width:100%;text-align:right;padding:0}.form-actions{flex-direction:column-reverse}.form-actions .button{width:100%}}@media(prefers-reduced-motion:reduce){*,*::before,*::after{scroll-behavior:auto!important;transition:none!important}}");
        out.println(".form-layout{display:block;width:min(100%,620px);max-width:620px;margin:46px auto 30px}.form-intro{margin-bottom:24px}.back-link{margin-bottom:24px}.form-intro h1{font-size:clamp(34px,5vw,42px);letter-spacing:-1.25px}.form-intro .subtitle{margin-top:7px}.form-card{width:100%}@media(max-width:700px){.form-layout{width:100%;margin:30px auto}.form-intro{margin-bottom:20px}.back-link{margin-bottom:20px}}");
        out.println("</style></head><body>");
    }

    private void finPage(PrintWriter out) {
        out.println("</body></html>");
    }

    private String echapper(String valeur) {
        if (valeur == null) {
            return "";
        }
        return valeur.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
