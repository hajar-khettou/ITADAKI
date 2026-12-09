const ecran = document.getElementById("ecran");
const app = document.getElementById("app");
const fichierPhoto = document.getElementById("fichier-photo");

const MOMENTS = {
    PETIT_DEJEUNER: { libelle: "Petit-déjeuner", emoji: "🥐" },
    DEJEUNER: { libelle: "Déjeuner", emoji: "🍽️" },
    COLLATION: { libelle: "Collation", emoji: "🍎" },
    DINER: { libelle: "Dîner", emoji: "🌙" }
};

const APPRECIATIONS = {
    EXCELLENT: { libelle: "Excellent", visage: "😄" },
    BON: { libelle: "Très bien", visage: "🙂" },
    MOYEN: { libelle: "Moyen", visage: "😐" },
    A_LIMITER: { libelle: "À limiter", visage: "😕" }
};

const MACROS = [
    { cle: "lipides", libelle: "Lipides", couleur: "var(--lipides)" },
    { cle: "proteines", libelle: "Protéines", couleur: "var(--proteines)" },
    { cle: "glucides", libelle: "Glucides", couleur: "var(--glucides)" },
    { cle: "fibres", libelle: "Fibres", couleur: "var(--fibres)" }
];

const MESSAGES_SCAN = [
    "Je regarde ton assiette",
    "Je repère les aliments",
    "J'estime les portions",
    "Je calcule les calories",
    "Je prépare ton bilan"
];

const ICONES = {
    retour: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="m15 18-6-6 6-6"/></svg>',
    poubelle: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 6h18"/><path d="M8 6V4h8v2"/><path d="M19 6l-1 14H6L5 6"/></svg>',
    camera: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14.5 4h-5L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-3l-2.5-3Z"/><circle cx="12" cy="13" r="3.5"/></svg>',
    importer: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><path d="m17 8-5-5-5 5"/><path d="M12 3v12"/></svg>',
    utilisateur: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/></svg>',
    calendrier: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="18" rx="3"/><path d="M16 2v4"/><path d="M8 2v4"/><path d="M3 10h18"/><path d="M8 14h.01"/><path d="M12 14h.01"/><path d="M16 14h.01"/><path d="M8 18h.01"/><path d="M12 18h.01"/></svg>',
    loupe: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="7"/><path d="m21 21-4.3-4.3"/></svg>',
    feuille: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 21c-4.4 0-8-3.1-8-7.5C4 8 12 3 12 3s8 5 8 10.5c0 4.4-3.6 7.5-8 7.5Z"/><path d="M12 21v-8"/><path d="m12 13 3-3"/></svg>'
};

const etat = {
    dateJournal: aujourdhui(),
    periode: 7,
    momentScan: null,
    recherche: "",
    minuterieScan: null
};

function aujourdhui() {
    const d = new Date();
    d.setHours(0, 0, 0, 0);
    return d;
}

function versIso(date) {
    const m = String(date.getMonth() + 1).padStart(2, "0");
    const j = String(date.getDate()).padStart(2, "0");
    return `${date.getFullYear()}-${m}-${j}`;
}

function objectif() {
    return Number(localStorage.getItem("itadaki.objectif")) || 2000;
}

function objectifsMacros(kcal = objectif()) {
    return {
        glucides: Math.round(kcal * 0.5 / 4),
        lipides: Math.round(kcal * 0.3 / 9),
        proteines: Math.round(kcal * 0.2 / 4),
        fibres: 30
    };
}

function esc(texte) {
    return String(texte ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[c]);
}

function nombre(valeur, decimales = 0) {
    return Number(valeur || 0).toLocaleString("fr-FR", { maximumFractionDigits: decimales });
}

function heure(dateIso) {
    return new Date(dateIso).toLocaleTimeString("fr-FR", { hour: "2-digit", minute: "2-digit" });
}

function libelleJour(date) {
    const ecart = Math.round((aujourdhui() - date) / 86400000);
    if (ecart === 0) return "Aujourd'hui";
    if (ecart === 1) return "Hier";
    return date.toLocaleDateString("fr-FR", { weekday: "long", day: "numeric", month: "long" });
}

async function api(url, options = {}) {
    const reponse = await fetch(url, options);
    if (reponse.status === 204) return null;
    const corps = await reponse.json().catch(() => null);
    if (!reponse.ok) {
        throw new Error(corps?.detail || corps?.title || `Erreur ${reponse.status}`);
    }
    return corps;
}

function toast(message) {
    document.querySelectorAll(".toast").forEach((t) => t.remove());
    const t = document.createElement("div");
    t.className = "toast";
    t.textContent = message;
    app.appendChild(t);
    setTimeout(() => t.remove(), 2900);
}

function anneau(taille, epaisseur, ratio, couleur) {
    const r = (taille - epaisseur) / 2;
    const c = 2 * Math.PI * r;
    const cible = c * (1 - Math.min(Math.max(ratio, 0), 1));
    return `<svg viewBox="0 0 ${taille} ${taille}">
        <circle class="piste" cx="${taille / 2}" cy="${taille / 2}" r="${r}" stroke-width="${epaisseur}"/>
        <circle class="jauge" cx="${taille / 2}" cy="${taille / 2}" r="${r}" stroke-width="${epaisseur}"
            stroke="${couleur}" stroke-dasharray="${c}" stroke-dashoffset="${c}" data-cible="${cible}"/>
    </svg>`;
}

function animerJauges() {
    requestAnimationFrame(() => requestAnimationFrame(() => {
        document.querySelectorAll(".jauge[data-cible]").forEach((j) => {
            j.style.strokeDashoffset = j.dataset.cible;
        });
    }));
}

function blocMacros(valeurs, references) {
    return `<div class="macros">${MACROS.map((m) => `
        <div class="macro">
            <div class="anneau">${anneau(62, 7, references[m.cle] ? valeurs[m.cle] / references[m.cle] : 0, m.couleur)}<span>${nombre(valeurs[m.cle])}g</span></div>
            <small>${m.libelle}</small>
        </div>`).join("")}</div>`;
}

function chargeur() {
    ecran.innerHTML = '<div class="chargeur"><span></span></div>';
}

function afficher(html) {
    ecran.innerHTML = `<div class="vue">${html}</div>`;
    ecran.scrollTop = 0;
    animerJauges();
}

function erreurHtml(message) {
    return `<div class="erreur"><span>⚠️</span><span>${esc(message)}</span></div>`;
}

function route() {
    clearInterval(etat.minuterieScan);
    const [chemin, requete] = location.hash.replace(/^#/, "").split("?");
    const [vue, id] = (chemin || "journal").split("/");
    const params = new URLSearchParams(requete || "");
    document.querySelectorAll(".nav a").forEach((a) => a.classList.toggle("actif", a.dataset.vue === vue || (vue === "repas" && a.dataset.vue === "journal")));
    document.querySelectorAll(".fond-modal").forEach((m) => m.remove());

    if (vue === "historique") return vueHistorique();
    if (vue === "scan") return vueScan(params.get("moment"));
    if (vue === "evolution") return vueEvolution();
    if (vue === "profil") return vueProfil();
    if (vue === "repas" && id) return vueRepas(id, params.has("nouveau"));
    return vueJournal();
}

async function vueJournal() {
    chargeur();
    let journal;
    try {
        journal = await api(`/api/journal?date=${versIso(etat.dateJournal)}`);
    } catch (e) {
        return afficher(erreurHtml(e.message));
    }
    const bilan = journal.bilan;
    const cible = objectif();
    const restant = Math.round(cible - bilan.calories);
    const estAujourdhui = etat.dateJournal.getTime() === aujourdhui().getTime();

    const sections = Object.entries(MOMENTS).map(([cle, moment]) => {
        const repas = journal.repas.filter((r) => r.moment === cle);
        const total = repas.reduce((s, r) => s + r.calories, 0);
        const lignes = repas.length
            ? `<div class="liste-repas">${repas.map((r, i) => ligneRepas(r, i)).join("")}</div>`
            : `<button class="repas-vide" data-scan="${cle}">Ajoute ton ${moment.libelle.toLowerCase()} en le prenant en photo 📸</button>`;
        return `
            <div class="section-titre">
                <h2>${moment.emoji} ${moment.libelle}</h2>
                <div style="display:flex;align-items:center;gap:10px">
                    ${total ? `<span class="total">${nombre(total)} kcal</span>` : ""}
                    <button class="ajouter" data-scan="${cle}" aria-label="Ajouter">+</button>
                </div>
            </div>${lignes}`;
    }).join("");

    afficher(`
        <div class="entete">
            <div>
                <div class="logo">${ICONES.feuille} itadaki</div>
                <div class="titre-journal">
                    <h1>Mon journal</h1>
                    <button class="bouton-rond calendrier" id="ouvrir-calendrier" aria-label="Choisir une date">${ICONES.calendrier}</button>
                </div>
            </div>
            <a class="bouton-rond profil" href="#profil" aria-label="Profil">${ICONES.utilisateur}</a>
        </div>
        <div class="navigateur-date">
            <button id="jour-precedent" aria-label="Jour précédent">‹</button>
            <button class="date-courante" id="date-courante">${esc(libelleJour(etat.dateJournal))}</button>
            <button id="jour-suivant" aria-label="Jour suivant" ${estAujourdhui ? "disabled" : ""}>›</button>
        </div>
        <div class="carte bilan">
            <div class="anneau-principal">
                ${anneau(190, 16, bilan.calories / cible, restant < 0 ? "var(--limiter)" : "var(--menthe)")}
                <div class="centre">
                    <div class="valeur">${nombre(Math.abs(restant))}</div>
                    <div class="legende">${restant < 0 ? "kcal en trop" : "kcal restantes"}</div>
                </div>
            </div>
            <div class="chiffres">
                <div><b>${nombre(bilan.calories)}</b>consommées</div>
                <div><b>${nombre(cible)}</b>objectif</div>
                <div><b>${bilan.nombreRepas}</b>repas</div>
            </div>
            ${blocMacros(bilan, objectifsMacros(cible))}
        </div>
        ${sections}
    `);

    document.getElementById("jour-precedent").onclick = () => {
        etat.dateJournal = new Date(etat.dateJournal.getTime() - 86400000);
        vueJournal();
    };
    document.getElementById("jour-suivant").onclick = () => {
        etat.dateJournal = new Date(etat.dateJournal.getTime() + 86400000);
        vueJournal();
    };
    document.getElementById("ouvrir-calendrier").onclick = () => ouvrirCalendrier();
    document.getElementById("date-courante").onclick = () => ouvrirCalendrier();
    brancherLiens();
}

function ligneRepas(r, i) {
    return `<button class="repas-ligne" data-repas="${r.id}" style="animation-delay:${i * 0.06}s">
        <img src="${r.photoUrl}" alt="" loading="lazy">
        <div class="infos">
            <div class="nom">${esc(r.nomPlat)}</div>
            <div class="details">${heure(r.dateHeure)} · ${nombre(r.glucides)}g G · ${nombre(r.lipides)}g L · ${nombre(r.proteines)}g P</div>
        </div>
        <span class="pastille ${r.appreciation}"></span>
        <span class="kcal">${nombre(r.calories)} kcal</span>
    </button>`;
}

function brancherLiens() {
    ecran.querySelectorAll("[data-repas]").forEach((b) => {
        b.onclick = () => { location.hash = `#repas/${b.dataset.repas}`; };
    });
    ecran.querySelectorAll("[data-scan]").forEach((b) => {
        b.onclick = () => { location.hash = `#scan?moment=${b.dataset.scan}`; };
    });
}

function momentParDefaut() {
    const h = new Date().getHours();
    if (h >= 5 && h < 11) return "PETIT_DEJEUNER";
    if (h >= 11 && h < 15) return "DEJEUNER";
    if (h >= 15 && h < 18) return "COLLATION";
    return "DINER";
}

function vueScan(moment) {
    etat.momentScan = MOMENTS[moment] ? moment : momentParDefaut();
    afficher(`
        <div class="entete">
            <div>
                <h1>Scanner un plat</h1>
                <div class="sous">Une photo suffit, l'IA s'occupe du reste</div>
            </div>
        </div>
        <div class="question-moment">C'est pour quel repas ?</div>
        <div class="puces" id="moments">
            ${Object.entries(MOMENTS).map(([cle, m]) => `<button class="puce ${cle === etat.momentScan ? "active" : ""}" data-moment="${cle}">${m.emoji} ${m.libelle}</button>`).join("")}
        </div>
        <div id="zone-scan">
            <div class="zone-photo" id="zone-photo">
                <div class="illustration">🥗</div>
                <h2>Importe la photo de ton plat</h2>
                <p>Choisis une photo où l'on voit bien toute l'assiette, idéalement vue du dessus. Tu peux aussi la glisser ici.</p>
                <div class="boutons-photo">
                    <button class="bouton principal" id="importer-photo">${ICONES.importer} Importer un plat</button>
                </div>
            </div>
        </div>
    `);

    document.querySelectorAll("#moments .puce").forEach((p) => {
        p.onclick = () => {
            etat.momentScan = p.dataset.moment;
            document.querySelectorAll("#moments .puce").forEach((x) => x.classList.toggle("active", x === p));
        };
    });
    document.getElementById("importer-photo").onclick = () => fichierPhoto.click();

    const zone = document.getElementById("zone-photo");
    zone.addEventListener("dragover", (e) => { e.preventDefault(); zone.classList.add("survol"); });
    zone.addEventListener("dragleave", () => zone.classList.remove("survol"));
    zone.addEventListener("drop", (e) => {
        e.preventDefault();
        zone.classList.remove("survol");
        const fichier = e.dataTransfer.files[0];
        if (fichier) analyserFichier(fichier);
    });
}

fichierPhoto.addEventListener("change", () => {
    const fichier = fichierPhoto.files[0];
    fichierPhoto.value = "";
    if (fichier) analyserFichier(fichier);
});

async function redimensionner(fichier) {
    try {
        const image = await createImageBitmap(fichier);
        const echelle = Math.min(1, 1280 / Math.max(image.width, image.height));
        const canvas = document.createElement("canvas");
        canvas.width = Math.round(image.width * echelle);
        canvas.height = Math.round(image.height * echelle);
        const ctx = canvas.getContext("2d");
        ctx.fillStyle = "#fff";
        ctx.fillRect(0, 0, canvas.width, canvas.height);
        ctx.drawImage(image, 0, 0, canvas.width, canvas.height);
        return await new Promise((ok) => canvas.toBlob((b) => ok(b || fichier), "image/jpeg", 0.88));
    } catch {
        return fichier;
    }
}

function ecranAnalyse(urlImage) {
    const etincelles = Array.from({ length: 7 }, (_, i) =>
        `<span class="etincelle" style="left:${15 + Math.random() * 70}%;top:${15 + Math.random() * 65}%;animation-delay:${i * 0.25}s"></span>`).join("");
    return `<div class="cadre-scan">
        <img src="${urlImage}" alt="">
        <div class="voile"></div>
        <span class="coin hg"></span><span class="coin hd"></span><span class="coin bg"></span><span class="coin bd"></span>
        ${etincelles}
        <div class="ligne"></div>
        <div class="statut-scan"><span class="points"><i></i><i></i><i></i></span><span id="message-scan">${MESSAGES_SCAN[0]}</span></div>
    </div>`;
}

function lancerMessages() {
    let i = 0;
    clearInterval(etat.minuterieScan);
    etat.minuterieScan = setInterval(() => {
        const el = document.getElementById("message-scan");
        if (!el) return clearInterval(etat.minuterieScan);
        i = (i + 1) % MESSAGES_SCAN.length;
        el.textContent = MESSAGES_SCAN[i];
    }, 1800);
}

async function analyserFichier(fichier) {
    if (!fichier.type.startsWith("image/")) {
        toast("Choisis une image 🙏");
        return;
    }
    if (!location.hash.startsWith("#scan")) {
        location.hash = "#scan";
        await new Promise((r) => setTimeout(r, 50));
    }
    const zone = document.getElementById("zone-scan");
    if (!zone) return;
    const photo = await redimensionner(fichier);
    const url = URL.createObjectURL(photo);
    zone.innerHTML = `<div class="analyse-en-cours">${ecranAnalyse(url)}</div>`;
    document.querySelectorAll("#moments .puce").forEach((p) => { p.disabled = true; });
    lancerMessages();

    const donnees = new FormData();
    donnees.append("photo", photo, "plat.jpg");
    donnees.append("moment", etat.momentScan);
    try {
        const repas = await api("/api/repas", { method: "POST", body: donnees });
        clearInterval(etat.minuterieScan);
        location.hash = `#repas/${repas.id}?nouveau`;
    } catch (e) {
        clearInterval(etat.minuterieScan);
        zone.innerHTML = `
            ${erreurHtml(e.message)}
            <div class="actions">
                <button class="bouton principal large" id="reessayer">${ICONES.importer} Importer une autre photo</button>
            </div>`;
        document.querySelectorAll("#moments .puce").forEach((p) => { p.disabled = false; });
        document.getElementById("reessayer").onclick = () => vueScan(etat.momentScan);
    } finally {
        setTimeout(() => URL.revokeObjectURL(url), 1000);
    }
}

function espacer(aliments) {
    const positions = aliments.map((a) => ({ x: a.positionX, y: a.positionY }));
    for (let tour = 0; tour < 60; tour++) {
        let bouge = false;
        for (let i = 0; i < positions.length; i++) {
            for (let j = i + 1; j < positions.length; j++) {
                const p = positions[i];
                const q = positions[j];
                const dx = q.x - p.x;
                const dy = q.y - p.y;
                if (Math.abs(dx) < 34 && Math.abs(dy) < 12) {
                    const decalage = (12 - Math.abs(dy)) / 2 + 0.5;
                    const sens = dy >= 0 ? 1 : -1;
                    p.y -= sens * decalage;
                    q.y += sens * decalage;
                    bouge = true;
                }
            }
        }
        positions.forEach((p) => { p.y = Math.min(90, Math.max(10, p.y)); p.x = Math.min(88, Math.max(12, p.x)); });
        if (!bouge) break;
    }
    return aliments.map((a, i) => ({ ...a, positionX: positions[i].x, positionY: positions[i].y }));
}

function etiquettes(aliments) {
    return espacer(aliments).map((a, i) => `
        <div class="etiquette ${a.positionX > 60 ? "gauche" : ""}" style="left:${a.positionX}%;top:${a.positionY}%;animation-delay:${0.4 + i * 0.15}s">
            <span class="bulle" style="animation-delay:${i * 0.3}s">${esc(a.emoji || "🍴")}</span>
            <span class="nom">${esc(a.nom)}</span>
        </div>`).join("");
}

async function vueRepas(id, nouveau) {
    chargeur();
    let repas;
    try {
        repas = await api(`/api/repas/${id}`);
    } catch (e) {
        return afficher(erreurHtml(e.message));
    }
    const appreciation = APPRECIATIONS[repas.appreciation] || APPRECIATIONS.MOYEN;
    const moment = MOMENTS[repas.moment];
    const date = new Date(repas.dateHeure);
    const derniere = repas.analyses.length;

    afficher(`
        <div class="heros" id="heros">
            <img src="${repas.photoUrl}" alt="${esc(repas.nomPlat)}">
            ${etiquettes(repas.aliments)}
            <div class="barre">
                <button class="bouton-rond" id="retour" aria-label="Retour">${ICONES.retour}</button>
                <button class="bouton-rond" id="supprimer" aria-label="Supprimer" style="color:var(--danger)">${ICONES.poubelle}</button>
            </div>
            ${repas.aliments.length ? '<button class="indice-etiquettes" id="basculer">Masquer les étiquettes</button>' : ""}
        </div>
        <div class="feuille">
            <div class="poignee"></div>
            <div class="titre-plat">
                <h1>${esc(repas.nomPlat)}</h1>
                <div class="meta">
                    <span>${esc(libelleJour(new Date(date.getFullYear(), date.getMonth(), date.getDate())))} à ${heure(repas.dateHeure)}</span>
                    ${repas.corrigeManuellement ? '<span class="badge orange">Corrigé par toi</span>' : ""}
                    ${derniere > 1 ? `<span class="badge">Analyse n°${derniere}</span>` : ""}
                </div>
            </div>

            ${repas.description ? `<p class="description">${esc(repas.description)}</p>` : ""}

            <div class="choix-moment">
                <span>Classé dans</span>
                <div class="puces" id="moment-repas">
                    ${Object.entries(MOMENTS).map(([cle, m]) => `<button class="puce ${cle === repas.moment ? "active" : ""}" data-moment="${cle}">${m.emoji} ${m.libelle}</button>`).join("")}
                </div>
            </div>

            <div class="verdict ${repas.appreciation}">
                <div class="gauche">
                    <div class="visage">${appreciation.visage}</div>
                    <div class="libelle">${appreciation.libelle}</div>
                </div>
                <div class="calories">${nombre(repas.calories)}<small>kcal</small></div>
            </div>

            <div class="carte">${blocMacros(repas, objectifsMacros())}</div>

            ${repas.conseil ? `<div class="conseil"><span class="icone">💡</span><span>${esc(repas.conseil)}</span></div>` : ""}

            <div class="actions">
                <button class="bouton principal large" id="valider">✅ C'est bon, merci !</button>
                <button class="bouton contour" id="pas-ca">🤔 Ce n'est pas ça</button>
                <button class="bouton contour" id="corriger">✏️ Corriger</button>
            </div>
            <div id="zone-reanalyse"></div>

            ${repas.aliments.length ? `
            <div class="carte">
                <h3>Dans ton assiette <small>${repas.aliments.length} aliment${repas.aliments.length > 1 ? "s" : ""}</small></h3>
                <div class="aliments">${repas.aliments.map((a, i) => `
                    <div class="aliment" style="animation-delay:${i * 0.06}s">
                        <span class="emoji">${esc(a.emoji || "🍴")}</span>
                        <span class="nom">${esc(a.nom)}<small>${nombre(a.quantiteGrammes)} g</small></span>
                        <span class="kcal">${nombre(a.calories)} kcal</span>
                    </div>`).join("")}
                </div>
            </div>` : ""}

            <div class="carte">
                <h3>Analyses de l'IA <small>${derniere} version${derniere > 1 ? "s" : ""}</small></h3>
                <div class="chronologie">${repas.analyses.slice().reverse().map((a) => `
                    <div class="etape ${a.numero === derniere ? "courante" : ""}">
                        <div class="haut"><span>${esc(a.nomPlat)}</span><span>${nombre(a.calories)} kcal</span></div>
                        <div class="bas">Analyse n°${a.numero} · ${new Date(a.dateHeure).toLocaleDateString("fr-FR")} à ${heure(a.dateHeure)}${a.aliments ? ` · ${esc(a.aliments)}` : ""}</div>
                        ${a.indications ? `<div class="remarque">Ta remarque : « ${esc(a.indications)} »</div>` : ""}
                    </div>`).join("")}
                </div>
            </div>
        </div>
    `);

    if (nouveau) {
        toast("Plat analysé ✨");
        history.replaceState(null, "", `#repas/${repas.id}`);
    }

    document.getElementById("retour").onclick = () => {
        if (history.length > 1 && !nouveau) history.back();
        else location.hash = "#journal";
    };
    document.getElementById("valider").onclick = () => {
        etat.dateJournal = new Date(date.getFullYear(), date.getMonth(), date.getDate());
        location.hash = "#journal";
        toast("Repas ajouté à ton journal 🎉");
    };
    document.getElementById("supprimer").onclick = () => confirmerSuppression(repas);
    document.querySelectorAll("#moment-repas .puce").forEach((p) => {
        p.onclick = async () => {
            if (p.classList.contains("active")) return;
            try {
                await api(`/api/repas/${repas.id}/moment`, {
                    method: "PATCH",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ moment: p.dataset.moment })
                });
                repas.moment = p.dataset.moment;
                document.querySelectorAll("#moment-repas .puce").forEach((x) => x.classList.toggle("active", x === p));
                toast(`Classé en ${MOMENTS[p.dataset.moment].libelle.toLowerCase()} ${MOMENTS[p.dataset.moment].emoji}`);
            } catch (e) {
                toast(e.message);
            }
        };
    });
    document.getElementById("corriger").onclick = () => ouvrirCorrection(repas);
    document.getElementById("pas-ca").onclick = () => ouvrirReanalyse(repas);
    const basculer = document.getElementById("basculer");
    if (basculer) {
        basculer.onclick = () => {
            const heros = document.getElementById("heros");
            heros.classList.toggle("sans-etiquettes");
            basculer.textContent = heros.classList.contains("sans-etiquettes") ? "Afficher les étiquettes" : "Masquer les étiquettes";
        };
    }
}

function ouvrirReanalyse(repas) {
    const zone = document.getElementById("zone-reanalyse");
    if (zone.innerHTML) {
        zone.innerHTML = "";
        return;
    }
    const suggestions = ["Ce n'est pas le bon plat", "La portion est plus petite", "La portion est plus grande", "Il manque un aliment", "Il y a un aliment en trop"];
    zone.innerHTML = `
        <div class="panneau">
            <h3>Oups, je me suis trompé ?</h3>
            <p>Dis-moi ce qui ne va pas, je relance l'analyse avec tes indications.</p>
            <div class="puces">${suggestions.map((s) => `<button class="puce" type="button">${s}</button>`).join("")}</div>
            <textarea id="indications" maxlength="1000" placeholder="Ex : c'est du tofu, pas du poulet, et il y a aussi du riz en dessous"></textarea>
            <button class="bouton principal" id="relancer">🔄 Relancer l'analyse</button>
        </div>`;
    const champ = document.getElementById("indications");
    zone.querySelectorAll(".puce").forEach((p) => {
        p.onclick = () => {
            champ.value = champ.value ? `${champ.value.trim()}. ${p.textContent}` : p.textContent;
            champ.focus();
        };
    });
    champ.focus();
    zone.scrollIntoView({ behavior: "smooth", block: "center" });

    document.getElementById("relancer").onclick = async () => {
        const indications = champ.value.trim();
        if (!indications) {
            champ.focus();
            toast("Écris-moi ce qui ne va pas ✍️");
            return;
        }
        const bouton = document.getElementById("relancer");
        bouton.disabled = true;
        bouton.textContent = "Analyse en cours...";
        const heros = document.getElementById("heros");
        const voile = document.createElement("div");
        voile.style.cssText = "position:absolute;inset:0;z-index:5";
        voile.innerHTML = ecranAnalyse(repas.photoUrl).replace('class="cadre-scan"', 'class="cadre-scan" style="height:100%;border-radius:0;aspect-ratio:auto"');
        heros.appendChild(voile);
        ecran.scrollTo({ top: 0, behavior: "smooth" });
        lancerMessages();
        try {
            await api(`/api/repas/${repas.id}/reanalyse`, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ indications })
            });
            clearInterval(etat.minuterieScan);
            await vueRepas(repas.id, false);
            toast("Nouvelle analyse prête 🔄");
        } catch (e) {
            clearInterval(etat.minuterieScan);
            voile.remove();
            bouton.disabled = false;
            bouton.textContent = "🔄 Relancer l'analyse";
            toast(e.message);
        }
    };
}

function modal(html) {
    const fond = document.createElement("div");
    fond.className = "fond-modal";
    fond.innerHTML = `<div class="modal"><div class="poignee" style="width:44px;height:5px;border-radius:5px;background:var(--gris-clair);margin:4px auto 10px"></div>${html}</div>`;
    fond.addEventListener("click", (e) => { if (e.target === fond) fond.remove(); });
    app.appendChild(fond);
    return fond;
}

function ouvrirCorrection(repas) {
    const champsMacros = [["calories", "Calories (kcal)"], ...MACROS.map((m) => [m.cle, `${m.libelle} (g)`])];
    const fond = modal(`
        <h2>✏️ Corriger le repas</h2>
        <form id="form-correction">
            <div class="champ"><label for="c-nom">Nom du plat</label><input type="text" id="c-nom" maxlength="200" required value="${esc(repas.nomPlat)}"></div>
            <div class="champ"><label for="c-moment">Moment</label>
                <select id="c-moment">${Object.entries(MOMENTS).map(([cle, m]) => `<option value="${cle}" ${cle === repas.moment ? "selected" : ""}>${m.emoji} ${m.libelle}</option>`).join("")}</select>
            </div>
            <div class="champs-macros">${champsMacros.map(([cle, libelle]) => `
                <div class="champ"><label for="c-${cle}">${libelle}</label><input type="number" id="c-${cle}" min="0" step="0.1" required value="${repas[cle]}"></div>`).join("")}
            </div>
            <div class="boutons">
                <button type="button" class="bouton secondaire" id="annuler">Annuler</button>
                <button type="submit" class="bouton principal">Enregistrer</button>
            </div>
        </form>`);
    fond.querySelector("#annuler").onclick = () => fond.remove();
    fond.querySelector("#form-correction").onsubmit = async (e) => {
        e.preventDefault();
        const corps = {
            nomPlat: fond.querySelector("#c-nom").value,
            moment: fond.querySelector("#c-moment").value
        };
        champsMacros.forEach(([cle]) => { corps[cle] = Number(fond.querySelector(`#c-${cle}`).value); });
        try {
            await api(`/api/repas/${repas.id}`, {
                method: "PUT",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(corps)
            });
            fond.remove();
            await vueRepas(repas.id, false);
            toast("Repas corrigé ✅");
        } catch (err) {
            toast(err.message);
        }
    };
}

function confirmerSuppression(repas) {
    const fond = modal(`
        <h2>Supprimer ce repas ?</h2>
        <p style="color:var(--gris);margin:-6px 0 16px">« ${esc(repas.nomPlat)} », sa photo et ses analyses seront définitivement supprimés.</p>
        <div class="boutons">
            <button class="bouton secondaire" id="annuler">Annuler</button>
            <button class="bouton danger" id="confirmer">Supprimer</button>
        </div>`);
    fond.querySelector("#annuler").onclick = () => fond.remove();
    fond.querySelector("#confirmer").onclick = async () => {
        try {
            await api(`/api/repas/${repas.id}`, { method: "DELETE" });
            fond.remove();
            location.hash = "#journal";
            toast("Repas supprimé 🗑️");
        } catch (e) {
            toast(e.message);
        }
    };
}

async function vueHistorique() {
    chargeur();
    let repas;
    try {
        repas = await api("/api/repas");
    } catch (e) {
        return afficher(erreurHtml(e.message));
    }
    afficher(`
        <div class="entete">
            <div>
                <h1>Historique</h1>
                <div class="sous">${repas.length} photo${repas.length > 1 ? "s" : ""} analysée${repas.length > 1 ? "s" : ""}</div>
            </div>
        </div>
        ${repas.length ? `<div class="recherche">${ICONES.loupe}<input type="search" id="recherche" placeholder="Rechercher un plat..." value="${esc(etat.recherche)}"></div>` : ""}
        <div id="resultats"></div>
    `);

    const dessiner = () => {
        const terme = etat.recherche.trim().toLowerCase();
        const filtres = repas.filter((r) => !terme || r.nomPlat.toLowerCase().includes(terme) || r.aliments.some((a) => a.nom.toLowerCase().includes(terme)));
        const zone = document.getElementById("resultats");
        if (!repas.length) {
            zone.innerHTML = `<div class="vide"><div class="grand-emoji">📷</div><h3>Pas encore de photo</h3><p>Scanne ton premier plat pour commencer ton historique.</p><a class="bouton principal" href="#scan" style="text-decoration:none">${ICONES.camera} Scanner un plat</a></div>`;
            return;
        }
        if (!filtres.length) {
            zone.innerHTML = '<div class="vide"><div class="grand-emoji">🔍</div><h3>Aucun résultat</h3><p>Essaie un autre mot.</p></div>';
            return;
        }
        const jours = new Map();
        filtres.forEach((r) => {
            const cle = r.dateHeure.slice(0, 10);
            if (!jours.has(cle)) jours.set(cle, []);
            jours.get(cle).push(r);
        });
        let index = 0;
        zone.innerHTML = [...jours.entries()].map(([cle, liste]) => {
            const [a, m, j] = cle.split("-").map(Number);
            const total = liste.reduce((s, r) => s + r.calories, 0);
            return `<div class="jour-titre"><h2>${esc(libelleJour(new Date(a, m - 1, j)))}</h2><span>${nombre(total)} kcal</span></div>
                <div class="grille">${liste.map((r) => `
                    <button class="vignette" data-repas="${r.id}" style="animation-delay:${Math.min(index++, 12) * 0.05}s">
                        <img src="${r.photoUrl}" alt="" loading="lazy">
                        <span class="kcal-flottant"><span class="pastille ${r.appreciation}"></span>${nombre(r.calories)} kcal</span>
                        <div class="texte">
                            <div class="nom">${esc(r.nomPlat)}</div>
                            <div class="details"><span>${MOMENTS[r.moment]?.emoji || ""} ${heure(r.dateHeure)}</span><span>${r.analyses.length > 1 ? `🔄 ${r.analyses.length}` : ""}</span></div>
                        </div>
                    </button>`).join("")}
                </div>`;
        }).join("");
        brancherLiens();
    };
    dessiner();
    const champ = document.getElementById("recherche");
    if (champ) {
        champ.oninput = () => {
            etat.recherche = champ.value;
            dessiner();
        };
    }
}

async function vueEvolution() {
    chargeur();
    let stats;
    try {
        stats = await api(`/api/statistiques?jours=${etat.periode}`);
    } catch (e) {
        return afficher(erreurHtml(e.message));
    }
    const cible = objectif();
    const joursRemplis = stats.jours.filter((j) => j.nombreRepas > 0);
    const dansObjectif = joursRemplis.filter((j) => j.calories <= cible * 1.05).length;
    const energie = {
        glucides: stats.moyenneGlucides * 4,
        proteines: stats.moyenneProteines * 4,
        lipides: stats.moyenneLipides * 9
    };
    const totalEnergie = energie.glucides + energie.proteines + energie.lipides;

    afficher(`
        <div class="entete">
            <div>
                <h1>Évolution</h1>
                <div class="sous">Suis ta consommation au fil des jours</div>
            </div>
        </div>
        <div class="segment ${etat.periode === 30 ? "droite" : ""}" id="segment">
            <span class="curseur"></span>
            <button data-periode="7" class="${etat.periode === 7 ? "actif" : ""}">7 jours</button>
            <button data-periode="30" class="${etat.periode === 30 ? "actif" : ""}">30 jours</button>
        </div>
        <div class="indicateurs">
            <div class="indicateur"><b>${nombre(stats.moyenneCalories)}</b><span>kcal / jour</span></div>
            <div class="indicateur" style="animation-delay:.05s"><b>${stats.totalRepas}</b><span>repas</span></div>
            <div class="indicateur" style="animation-delay:.1s"><b>${dansObjectif}/${joursRemplis.length}</b><span>jours dans l'objectif</span></div>
        </div>
        <div class="carte">
            <h3>Calories par jour <small>objectif ${nombre(cible)} kcal</small></h3>
            ${graphique(stats.jours, cible)}
        </div>
        <div class="carte">
            <h3>Moyenne des macros <small>par jour renseigné</small></h3>
            ${totalEnergie ? `<div class="repartition">
                <div style="width:${energie.glucides / totalEnergie * 100}%;background:var(--glucides)"></div>
                <div style="width:${energie.proteines / totalEnergie * 100}%;background:var(--proteines);animation-delay:.15s"></div>
                <div style="width:${energie.lipides / totalEnergie * 100}%;background:var(--lipides);animation-delay:.3s"></div>
            </div>` : '<p style="color:var(--gris);margin:0">Pas encore de données sur cette période.</p>'}
            <div class="legende-macros">
                ${MACROS.map((m) => {
                    const valeur = stats[`moyenne${m.cle[0].toUpperCase()}${m.cle.slice(1)}`];
                    const part = m.cle !== "fibres" && totalEnergie ? ` · ${Math.round(energie[m.cle] / totalEnergie * 100)} %` : "";
                    return `<div><i style="background:${m.couleur}"></i>${m.libelle}<b>${nombre(valeur)} g${part}</b></div>`;
                }).join("")}
            </div>
        </div>
    `);

    document.querySelectorAll("#segment button").forEach((b) => {
        b.onclick = () => {
            const periode = Number(b.dataset.periode);
            if (periode === etat.periode) return;
            etat.periode = periode;
            document.getElementById("segment").classList.toggle("droite", periode === 30);
            setTimeout(vueEvolution, 200);
        };
    });
}

function graphique(jours, cible) {
    const largeur = 340;
    const hauteur = 200;
    const bas = 22;
    const haut = 12;
    const max = Math.max(cible * 1.2, ...jours.map((j) => j.calories));
    const pas = largeur / jours.length;
    const epaisseur = Math.max(4, Math.min(26, pas * 0.6));
    const y = (v) => hauteur - bas - (v / max) * (hauteur - bas - haut);
    const barres = jours.map((j, i) => {
        const x = i * pas + (pas - epaisseur) / 2;
        const h = Math.max(j.calories ? 4 : 0, hauteur - bas - y(j.calories));
        const [a, m, d] = j.date.split("-").map(Number);
        const date = new Date(a, m - 1, d);
        const afficherLibelle = jours.length <= 7 || i % 5 === 0 || i === jours.length - 1;
        const libelle = jours.length <= 7
            ? date.toLocaleDateString("fr-FR", { weekday: "short" }).replace(".", "")
            : `${d}/${m}`;
        const couleur = j.calories > cible * 1.05 ? "var(--limiter)" : "var(--menthe)";
        return `<g>
            <rect x="${x}" y="${hauteur - bas - (hauteur - bas - haut)}" width="${epaisseur}" height="${hauteur - bas - haut}" rx="${epaisseur / 2}" fill="var(--fond)"/>
            ${h ? `<rect class="barre" x="${x}" y="${hauteur - bas - h}" width="${epaisseur}" height="${h}" rx="${Math.min(epaisseur / 2, h / 2)}" fill="${couleur}" style="animation-delay:${i * (jours.length <= 7 ? 0.07 : 0.02)}s"><title>${date.toLocaleDateString("fr-FR")} : ${nombre(j.calories)} kcal (${j.nombreRepas} repas)</title></rect>` : ""}
            ${afficherLibelle ? `<text x="${x + epaisseur / 2}" y="${hauteur - 6}" text-anchor="middle">${libelle}</text>` : ""}
        </g>`;
    }).join("");
    return `<svg class="graphique" viewBox="0 0 ${largeur} ${hauteur}" preserveAspectRatio="none">
        ${barres}
        <line class="objectif" x1="0" x2="${largeur}" y1="${y(cible)}" y2="${y(cible)}"/>
    </svg>`;
}

function vueProfil() {
    const cible = objectif();
    afficher(`
        <div class="profil-tete">
            <div class="avatar">${ICONES.utilisateur}</div>
            <h1>Mon profil</h1>
            <p>Personnalise tes objectifs</p>
        </div>
        <div class="carte reglage">
            <h3>Objectif calorique quotidien</h3>
            <div class="valeur"><span id="valeur-objectif">${nombre(cible)}</span> <small>kcal</small></div>
            <input type="range" id="objectif" min="1200" max="4000" step="50" value="${cible}">
            <div class="objectifs-macros" id="objectifs-macros"></div>
        </div>
        <div class="carte" style="text-align:center;color:var(--gris)">
            <div style="font-size:1.6rem">いただきます</div>
            <div style="margin-top:6px;font-size:.9rem">Itadaki · POC Spring AI · EPITA 2026</div>
        </div>
    `);
    const curseur = document.getElementById("objectif");
    const majMacros = () => {
        const kcal = Number(curseur.value);
        const o = objectifsMacros(kcal);
        document.getElementById("valeur-objectif").textContent = nombre(kcal);
        document.getElementById("objectifs-macros").innerHTML = MACROS.map((m) =>
            `<div><b style="color:${m.couleur}">${o[m.cle]} g</b><span>${m.libelle}</span></div>`).join("");
    };
    curseur.oninput = majMacros;
    curseur.onchange = () => {
        localStorage.setItem("itadaki.objectif", curseur.value);
        toast("Objectif enregistré 🎯");
    };
    majMacros();
}

const NOMS_JOURS = ["L", "M", "M", "J", "V", "S", "D"];

async function ouvrirCalendrier() {
    let mois = new Date(etat.dateJournal.getFullYear(), etat.dateJournal.getMonth(), 1);
    const fond = modal('<div id="calendrier"></div>');
    const zone = fond.querySelector("#calendrier");

    const dessiner = async () => {
        const moisIso = `${mois.getFullYear()}-${String(mois.getMonth() + 1).padStart(2, "0")}`;
        const auj = aujourdhui();
        const estMoisCourant = mois.getFullYear() === auj.getFullYear() && mois.getMonth() === auj.getMonth();
        let jours = [];
        try {
            jours = await api(`/api/calendrier?mois=${moisIso}`);
        } catch (e) {
            toast(e.message);
        }
        const parDate = new Map(jours.map((j) => [j.date, j]));
        const premier = (mois.getDay() + 6) % 7;
        const nbJours = new Date(mois.getFullYear(), mois.getMonth() + 1, 0).getDate();
        const cible = objectif();
        const cases = [];
        for (let i = 0; i < premier; i++) cases.push('<span class="case blanche"></span>');
        for (let d = 1; d <= nbJours; d++) {
            const date = new Date(mois.getFullYear(), mois.getMonth(), d);
            const bilan = parDate.get(versIso(date));
            const futur = date > auj;
            const classes = ["case"];
            if (date.getTime() === auj.getTime()) classes.push("aujourdhui");
            if (date.getTime() === etat.dateJournal.getTime()) classes.push("choisie");
            const point = bilan && bilan.nombreRepas
                ? `<i class="point ${bilan.calories > cible * 1.05 ? "trop" : ""}"></i>`
                : "";
            const titre = bilan && bilan.nombreRepas ? `${nombre(bilan.calories)} kcal, ${bilan.nombreRepas} repas` : "Aucun repas";
            cases.push(`<button class="${classes.join(" ")}" data-jour="${d}" ${futur ? "disabled" : ""} title="${titre}" style="animation-delay:${d * 0.008}s">${d}${point}</button>`);
        }
        const libelleMois = mois.toLocaleDateString("fr-FR", { month: "long", year: "numeric" });
        zone.innerHTML = `
            <div class="calendrier-tete">
                <button class="bouton-rond" id="mois-precedent" aria-label="Mois précédent">‹</button>
                <h2>${esc(libelleMois)}</h2>
                <button class="bouton-rond" id="mois-suivant" aria-label="Mois suivant" ${estMoisCourant ? "disabled" : ""}>›</button>
            </div>
            <div class="grille-calendrier">
                ${NOMS_JOURS.map((n) => `<span class="nom-jour">${n}</span>`).join("")}
                ${cases.join("")}
            </div>
            <div class="legende-calendrier">
                <span><i class="point"></i> Dans l'objectif</span>
                <span><i class="point trop"></i> Au-dessus</span>
            </div>
            <div class="boutons">
                <button class="bouton secondaire" id="fermer-calendrier">Fermer</button>
                <button class="bouton principal" id="aller-aujourdhui">Aujourd'hui</button>
            </div>`;

        zone.querySelector("#mois-precedent").onclick = () => {
            mois = new Date(mois.getFullYear(), mois.getMonth() - 1, 1);
            dessiner();
        };
        zone.querySelector("#mois-suivant").onclick = () => {
            if (estMoisCourant) return;
            mois = new Date(mois.getFullYear(), mois.getMonth() + 1, 1);
            dessiner();
        };
        zone.querySelectorAll(".case[data-jour]").forEach((c) => {
            c.onclick = () => choisir(new Date(mois.getFullYear(), mois.getMonth(), Number(c.dataset.jour)));
        });
        zone.querySelector("#fermer-calendrier").onclick = () => fond.remove();
        zone.querySelector("#aller-aujourdhui").onclick = () => choisir(aujourdhui());
    };

    const choisir = (date) => {
        etat.dateJournal = date;
        fond.remove();
        if (location.hash !== "#journal") location.hash = "#journal";
        else vueJournal();
    };

    dessiner();
}

window.addEventListener("hashchange", route);
route();
