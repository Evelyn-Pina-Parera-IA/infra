# METODOLOGIA DE DESENVOLUPAMENT PER A MODELS D'IA

## 1. Objectiu i abast

Aquesta metodologia estableix el procediment obligatori que han de seguir tots els models d'intel·ligència artificial que participin en el desenvolupament, manteniment o modificació del programari del projecte.

L'objectiu és garantir que el desenvolupament sigui estructurat, verificable, traçable i auditable, reduint els errors, les interpretacions incorrectes dels requisits i les implementacions que no responguin a les necessitats del projecte.

La metodologia es fonamenta en tres pilars:

- **Specification-Driven Development (SDD):** el desenvolupament parteix d'especificacions documentades.
- **Test-Driven Development (TDD):** les proves precedeixen la implementació.
- **Git/GitHub:** el control de versions i la revisió independent garanteixen la qualitat abans de la integració.

Tots els agents hauran de complir aquestes normes sense excepcions.

---

## 2. Specification-Driven Development (SDD)

### 2.1. Documentació de les especificacions

Abans d'iniciar qualsevol desenvolupament, s'hauran de definir i documentar les especificacions corresponents.

Les especificacions constitueixen la font de veritat del projecte i determinen què s'ha d'implementar, quin comportament s'espera i quines condicions s'han de complir.

Cada especificació haurà d'incloure obligatòriament:

- **Identificador:** codi únic per identificar l'especificació.
- **Data:** data de creació o de la darrera modificació.
- **Autor:** persona o agent responsable de redactar-la.
- **Versió:** número de versió segons el sistema de versionat definit en aquest document.
- **Stakeholders:** identificació de totes les persones o rols implicats en el projecte.
- **Requisits:** descripció de les funcionalitats i comportaments esperats.
- **Criteris d'acceptació:** condicions objectives que permeten determinar si cada requisit s'ha implementat correctament.

No es podrà iniciar una implementació si els requisits no estan prou definits per poder ser verificats.

### 2.2. Versionat de les especificacions

Les especificacions seguiran el sistema de versionat semàntic `MAJOR.MINOR.PATCH` (`X.Y.Z`).

- **MAJOR (X):** canvis incompatibles, modificacions importants dels requisits o canvis estructurals que alteren el comportament esperat.
- **MINOR (Y):** incorporació de nous requisits o ampliacions de funcionalitats compatibles amb les especificacions existents.
- **PATCH (Z):** correccions, aclariments o millores de redacció que no alteren els requisits ni el comportament esperat.

Qualsevol modificació d'una especificació haurà de quedar documentada i comportarà l'actualització de la seva versió.

### 2.3. Definició dels requisits i stakeholders

Els stakeholders representen totes les persones, rols o parts interessades que participen en el projecte o que es veuen afectades pel seu funcionament.

Els requisits s'hauran de redactar mitjançant una estructura clara:

**Stakeholder + verb en present + complement.**

Exemples:

- Administrador gestiona els comptes dels usuaris.
- Usuari consulta el seu historial de comandes.
- Sistema valida les credencials abans de permetre l'accés.

Els requisits hauran de ser concrets, inequívocs, coherents i verificables. S'hauran d'evitar expressions subjectives com ara «ràpid», «fàcil» o «segur» sense una definició mesurable.

### 2.4. Criteris d'acceptació

Cada requisit haurà de disposar d'un o més criteris d'acceptació que defineixin les condicions necessàries perquè es pugui considerar correctament implementat.

Els criteris hauran de ser:

- **Objectius:** no dependran d'interpretacions subjectives.
- **Mesurables:** permetran determinar si es compleixen o no.
- **Verificables:** es podran comprovar mitjançant proves.
- **Complets:** contemplaran els casos normals, els casos límit i les situacions d'error rellevants.

Exemple:

**Requisit:** El sistema valida la contrasenya de l'usuari durant el registre.

**Criteris d'acceptació:**
1. La contrasenya conté un mínim de 8 caràcters.
2. La contrasenya conté almenys una lletra majúscula.
3. La contrasenya conté almenys una lletra minúscula.
4. La contrasenya conté almenys un número.
5. El sistema rebutja les contrasenyes que no compleixen les condicions anteriors.

Els criteris d'acceptació seran la base per dissenyar les proves automatitzades de la fase TDD.

---

## 3. Test-Driven Development (TDD)

### 3.1. Principi general

Tot desenvolupament haurà de seguir la metodologia TDD, basada en el cicle **Red-Green-Refactor**.

Les proves s'hauran d'escriure abans de desenvolupar la funcionalitat que validen. No es podrà considerar una funcionalitat finalitzada si no disposa de proves automatitzades que verifiquin els seus criteris d'acceptació.

### 3.2. Cicle Red-Green-Refactor

El desenvolupament seguirà obligatòriament les tres fases següents:

**1. RED — Prova fallida**

- Escriure les proves automatitzades a partir dels criteris d'acceptació.
- Executar-les abans d'implementar la funcionalitat.
- Comprovar que fallen pel motiu esperat, és a dir, perquè el comportament encara no està implementat o no compleix el requisit.

**2. GREEN — Prova superada**

- Implementar el mínim codi necessari per satisfer els requisits.
- Executar novament les proves.
- Comprovar que totes les proves passen sense introduir regressions en les funcionalitats existents.

**3. REFACTOR — Optimització**

- Revisar i millorar l'estructura del codi.
- Eliminar duplicacions i complexitat innecessària.
- Millorar la llegibilitat, el manteniment i l'eficiència.
- Tornar a executar totes les proves per garantir que el comportament no ha canviat.

Aquest cicle es repetirà tantes vegades com sigui necessari fins a completar tots els requisits.

### 3.3. Integritat de les proves

Els agents no podran modificar, eliminar, desactivar ni relaxar proves o criteris d'acceptació amb l'única finalitat d'aconseguir que una implementació les superi.

Qualsevol modificació de les proves haurà d'estar justificada per un canvi documentat en les especificacions.

Les proves hauran de cobrir tant els casos positius com els negatius, els casos límit i els errors previsibles.

---

## 4. Control de versions i revisió (Git/GitHub)

### 4.1. Gestió de branques

Tot desenvolupament haurà de realitzar-se en una branca nova, independent de la branca principal.

La branca `master` haurà d'estar protegida i no s'hi permetran modificacions directes ni commits procedents d'agents sense passar pel procés de revisió establert.

Es recomana utilitzar una nomenclatura consistent:

- `feature/nom-funcionalitat`: noves funcionalitats.
- `fix/nom-correccio`: correccions d'errors.
- `refactor/nom-modul`: refactoritzacions.
- `test/nom-proves`: incorporació o modificació de proves.

### 4.2. Pull Requests (PR)

Quan un desenvolupament estigui finalitzat, l'agent responsable haurà de crear una Pull Request per proposar-ne la integració a `master`.

Cada PR haurà d'incloure:

- Descripció del canvi realitzat.
- Referència a les especificacions afectades.
- Requisits implementats.
- Proves incorporades o modificades.
- Resultats de les proves automatitzades.
- Resultats de les comprovacions de CI.
- Possibles limitacions o incidències conegudes.

### 4.3. Revisió independent mitjançant dos agents d'IA

Totes les Pull Requests hauran de ser revisades per dos agents d'intel·ligència artificial independents, amb responsabilitats diferenciades.

**Agent 1 — QA (Quality Assurance)**

Responsable de verificar la qualitat i la correcció del desenvolupament.

Haurà de:

- Comprovar que la implementació compleix les especificacions.
- Verificar la correspondència entre requisits i proves.
- Revisar la cobertura dels criteris d'acceptació.
- Executar o verificar les proves automatitzades.
- Detectar errors funcionals, regressions i problemes de qualitat.
- Comprovar que les comprovacions de CI s'han superat.

El QA haurà d'emetre un dictamen amb els problemes detectats i una recomanació d'aprovació o rebuig.

**Agent 2 — Devil's Advocate**

Responsable d'actuar com a revisor adversarial i jutge crític del dictamen del QA.

La seva funció no serà confirmar automàticament la revisió anterior, sinó qüestionar-la i intentar trobar problemes que hagin pogut passar desapercebuts.

Haurà de:

- Revisar independentment les especificacions, el codi i les proves.
- Buscar errors lògics i casos límit no contemplats.
- Intentar identificar maneres en què la implementació podria fallar.
- Detectar requisits interpretats incorrectament o implementats parcialment.
- Qüestionar les conclusions del QA i comprovar que estan justificades.
- Identificar proves insuficients, contradiccions i possibles regressions.

El Devil's Advocate haurà d'emetre un dictamen independent, justificant si considera que la revisió del QA és correcta i si el desenvolupament compleix els requisits.

### 4.4. Condicions d'aprovació

Una Pull Request només podrà integrar-se a `master` quan es compleixin totes les condicions següents:

1. Tots els criteris d'acceptació estan verificats.
2. Totes les proves automatitzades estan superades.
3. Totes les comprovacions obligatòries de CI estan superades.
4. El QA ha aprovat el desenvolupament.
5. El Devil's Advocate ha aprovat el desenvolupament després de la seva revisió independent.
6. No hi ha incidències crítiques o bloquejants pendents de resolució.

Si qualsevol dels dos agents rebutja la PR, el desenvolupament haurà de corregir les incidències i tornar a passar pel procés de revisió.

No es permetrà integrar canvis mitjançant l'aprovació automàtica, la revisió superficial o l'omissió d'alguna de les fases.

---

## 5. Principis innegociables

Tots els agents hauran de respectar els principis següents durant tot el cicle de desenvolupament:

1. No s'implementa sense especificació.
2. No es desenvolupa sense proves prèvies.
3. No es modifica el comportament esperat sense actualitzar les especificacions.
4. No es considera una funcionalitat finalitzada sense verificar-ne els criteris d'acceptació.
5. No es poden relaxar les proves per justificar una implementació incorrecta.
6. No es modifica directament la branca principal.
7. No s'integra cap canvi sense una PR.
8. No s'aprova cap PR sense la revisió independent dels dos agents.
9. No s'integra cap canvi amb proves o comprovacions de CI fallides.

**La qualitat del programari no es determina per la quantitat de codi generat, sinó pel grau de compliment de les especificacions i per la verificació independent del resultat.**