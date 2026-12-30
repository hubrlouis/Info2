import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.sql.*;
import java.text.ParseException;
/**
* Classe gerant la connexion a la base de donnees
*/
public class RestoConnexion {
/**
* Login et mot de passe de l'utilisateur
*/
String userId, password;
/**
* Code de l'employe
*/
String idEmp;
/**
* Date courante
*/
MyDate dateCourante;
/**
* Pour connexion a la base INSA2
*/
Connection connexion;
/**
* Pour instructions simples (select, lock...)
*/
Statement r_select;
/**
* Pour ajouts de reservations
*/
PreparedStatement r_insert;
/**
* Pour modifications de reservations
*/
PreparedStatement r_update;
/**
* Pour suppressions de reservations futures
*/
PreparedStatement r_delete;
/**
* Pour suppressions de reservations anterieures
*/
PreparedStatement r_payer;
/**
* Pour ajouts de une categorie d employe a un restaurant
*/
PreparedStatement r_tarifs;
/**
* Tampon de lecture pour la saisie des requetes en mode console
*/
static BufferedReader br =
new BufferedReader (new InputStreamReader (System.in));

/**
* CONSTRUCTEUR etablissant une connexion avec la base (attribut connexion).
* @param uid le nom de l'utilisateur
* @param pwd le mot de passe de l'utilisateur
* @throws Exception si erreur lors de la connexion a la base de donnees
*/
public RestoConnexion (String uid, String pwd) throws Exception {
Class.forName("org.postgresql.Driver"); // Chargement du driver
userId = uid;
password = pwd;
connexion = DriverManager.getConnection (
"jdbc:postgresql://psqlstpi-vmp-app01.educ.insa/INSA2",
userId, password);
connexion.setAutoCommit(false);
r_select =
connexion.createStatement (ResultSet.TYPE_SCROLL_INSENSITIVE,
ResultSet.CONCUR_READ_ONLY);

// Noms de tables et de colonnes adaptes au schema reel de la base :
// tables suffixes _lohubert ; pour Reservations, les colonnes sont
// (e = employe, d = date, r = restaurant). Pour Tarifs, l'INSERT
// nomme explicitement ses colonnes (r, cat, p).
r_insert = connexion.prepareStatement(
"INSERT INTO Reservations_lohubert (e, d, r) VALUES (?,?,?)");
r_update = connexion.prepareStatement(
"UPDATE Reservations_lohubert SET r = ? "+
"WHERE e=? AND d=?");
r_delete = connexion.prepareStatement(
"DELETE FROM Reservations_lohubert "+
"WHERE e=? AND d=?");
r_payer = connexion.prepareStatement (
"DELETE FROM Reservations_lohubert "+
"WHERE e=? AND d < ?");
r_tarifs =
connexion.prepareStatement(
"INSERT INTO Tarifs_lohubert (r, cat, p) VALUES (?,?,?)");
}

/**
* Methode posant une question a l'utilisateur et retournant la donnee saisie.
* @param prompt la question posee a l'utilisateur
* @return la chaine de caracteres reponse de l'utilisateur
*/
private static String acquisition (final String prompt) {
String chaine = "";
System.out.print(prompt+ " > ");
System.out.flush();
try {
chaine = br.readLine();
}
catch(java.io.IOException e) {
System.out.println(e + "ds lecture de <" + prompt+ ">");
}
return (chaine);
}

/**
* Cloture des instructions puis de la session.
* @throws SQLException
*/
public void terminer () throws SQLException {
r_select.close();
r_insert.close();
r_update.close();
r_delete.close();
r_payer.close();
r_tarifs.close();
connexion.close();
}

/**
* Mise a jour de l'attribut dateCourante.
* @param date la nouvelle date
* @throws ParseException si la nouvelle date n'est pas au bon format
*/
public void setDate(String date) throws ParseException {
dateCourante = new MyDate(date);
}

/**
* Mise a jour de l'attribut idEmp.
* @param emp la nouvelle valeur de l'attribut idEmp
*/
public void setEmp (String emp) {
idEmp = emp;
}

/*************************************************************************
* Requetes de selection
*************************************************************************/

/**
* SELECTION: verification de l'existence du code employe.
* @param id le code employe a verifier
* @return vrai si le code existe dans la base
* @throws SQLException si erreur lors de l'execution de la requete SQL
*/
public boolean verifEmp (String id) throws SQLException {
		// Le code employe est lie comme valeur et n'est jamais interprete comme SQL.
	try (PreparedStatement rechercheEmp = connexion.prepareStatement(
			"SELECT 1 FROM Employes_lohubert WHERE E = ?")) {
		rechercheEmp.setString(1, id);
		try (ResultSet res = rechercheEmp.executeQuery()) {
			return res.next();
		}
	}
}

/**
* SELECTION: liste des restaurants.
* @return un tableau de chaines a 1 dimension qui contient exactement
* les restaurants existants
* @throws SQLException si erreur lors de l'execution de la requete SQL
*/
public String[] requeteResto() throws SQLException {
    ResultSet res = r_select.executeQuery("SELECT r FROM Restaurants_lohubert");
		res.last();
		String[] restos = new String[res.getRow()];
		res.beforeFirst();
		int i = 0;
		while(res.next()) {
			restos[i] = res.getString("r");
			i++;
		}
		return restos;
}

/**
* SELECTION: liste des reservations anterieures a la date courante.
* @return un tableau de chaines a 2 dimensions. Pour n reservations
* passees, le tableau rendu contient n lignes et 3 colonnes
* (une ligne par date); la premiere colonne contient les dates
* (sous forme de chaine), la deuxieme colonne contient le nom d'un
* restaurant, et la troisieme contient le prix du repas
* @throws SQLException si erreur lors de l'execution de la requete SQL
* @throws ParseException si erreur de format
*/
public String[][] requeteConso() throws SQLException, ParseException {
    java.sql.Date datesql = dateCourante.toSQLDate();
		// Filtre ajoute sur l'employe connecte (idEmp) : sans lui, la
		// requete remontait les consommations de TOUS les employes.
		ResultSet res = r_select.executeQuery("SELECT Reservations_lohubert.r, Reservations_lohubert.d, p FROM Reservations_lohubert, Tarifs_lohubert, Employes_lohubert WHERE d < '" + datesql + "' AND Reservations_lohubert.e = Employes_lohubert.e AND Tarifs_lohubert.cat = Employes_lohubert.cat AND Tarifs_lohubert.r = Reservations_lohubert.r AND Reservations_lohubert.e = '" + idEmp + "'");
		res.last();
		String [][] consos = new String[res.getRow()][3];
		res.beforeFirst();
		int i = 0;
		while(res.next()) {
			consos[i][0] = res.getString("d");
			consos[i][1] = res.getString("r");
			consos[i][2] = res.getString("p");
			i++;
		}
		return consos;
}

/**
* SELECTION: recapitulatif des reservations anterieures a la date courante.
* @return un tableau de chaines. Le tableau rendu contient 3 cases.
* Il contient dans l'ordre le nombre total de reservations passees
* (premiere case), le nombre total de restaurants frequentes (deuxieme
* case) et la somme due (troisieme case).
* ATTENTION: il est fortement conseille de ne pas utiliser le tableau
* de resultat de requeteConso, car ce serait beaucoup plus
* problematique que de tout reecrire.
* En revanche, cette methode s'inspire assez fortement de la methode
* requeteConso, en particulier dans la partie "where" du "select".
* NB: penser au cas ou l'employe n'a pas de reservations passees.
* "sum()" calcule sur une colonne vide ne rend pas "0"
* mais "NULL", contrairement a "count()" qui rend bien "0"
* @throws SQLException si erreur lors de l'execution de la requete SQL
*/
public String[] requeteTotal() throws SQLException {
		java.sql.Date datesql = dateCourante.toSQLDate();
		// Meme filtre employe que dans requeteConso().
		ResultSet res = r_select.executeQuery("SELECT COUNT(*), COUNT(DISTINCT Reservations_lohubert.r), SUM(p) FROM Reservations_lohubert, Tarifs_lohubert, Employes_lohubert WHERE d < '" + datesql + "' AND Reservations_lohubert.e = Employes_lohubert.e AND Tarifs_lohubert.cat = Employes_lohubert.cat AND Tarifs_lohubert.r = Reservations_lohubert.r AND Reservations_lohubert.e = '" + idEmp + "'");
		String [] total = new String[3];
		res.next();
		total[0] = res.getString(1);
		total[1] = res.getString(2);
		total[2] = res.getString(3);
		// SUM() renvoie NULL quand il n'y a aucune reservation passee
		// (contrairement a COUNT()) : on affiche "0" au lieu de null.
		if (total[2] == null) total[2] = "0";
		return total;
	}

/*************************************************************************
* Requetes de mise a jour
*************************************************************************/

/**
* MAJ: ajout d'un nouveau restaurant.
* Cette methode permet d'ajouter un restaurant.
*
* /!\ ATTENTION /!\
* Une ville ne peut pas avoir plus de 10 restaurants.
* Si 10 restaurants existent deja dans la ville ou se trouve le
* restaurant a ajouter, alors le restaurant n'est pas ajoute.
* Vous devez de-commenter la ligne try{, la ligne catch... et les deux
* suivantes, et taper votre code entre les accolades de try{ et catch...
* @param nomresto nom du restaurant a ajouter (chaine de caracteres).
* @param villeresto nom de la ville du restaurant (chaine de caracteres).
* @param capresto capacite du restaurant (entier).
* @return une chaine de caracteres indiquant un message d'erreur,
* ou NULL si la transaction est correcte
* @throws SQLException si erreur lors de l'execution de la requete SQL
* @throws ParseException si erreur de format
*/
public String addResto(String nomresto,String villeresto,int capresto)
			throws SQLException, ParseException {
		try{
			r_select.executeUpdate("LOCK TABLE Restaurants_lohubert IN EXCLUSIVE MODE");

			try (PreparedStatement insertResto = connexion.prepareStatement(
					"INSERT INTO Restaurants_lohubert VALUES (?,?,?)")) {
				insertResto.setString(1, nomresto);
				insertResto.setString(2, villeresto);
				insertResto.setInt(3, capresto);
				insertResto.executeUpdate();
			}

			int resultatcompte;
			try (PreparedStatement compte = connexion.prepareStatement(
					"SELECT COUNT(*) FROM Restaurants_lohubert WHERE v = ?")) {
				compte.setString(1, villeresto);
				try (ResultSet resultat = compte.executeQuery()) {
					resultat.next();
					resultatcompte = resultat.getInt(1);
				}
			}

			if(resultatcompte > 10) {
				connexion.rollback();
				return "La ville contient trop de restos";
			}

			connexion.commit();
			return null;
		}catch(SQLException se){
			// Annule la transaction et l'insertion eventuelle avant de retourner l'erreur.
			connexion.rollback();
			return "ERREUR : "+se+". "+nomresto+" n a pas ete ajoute";
		}
	}

/*************************************************************************
* Nouvelle requete de selection
*************************************************************************/

/**
* SELECTION: liste des reservations pour les 30 jours a venir.
* @return un tableau de chaines a 2 dimensions: 30 lignes et 2 colonnes
* (une ligne par date); la premiere colonne contient les dates
* (sous forme de chaine), et la seconde contient le nom d'un
* restaurant (en cas de reservation pour cette date) ou la chaine vide
* (non pas NULL)
* @throws SQLException si erreur lors de l'execution de la requete SQL
*/
public String[][] requeteReserv() throws SQLException {
		// Principe : pour chacun des 30 prochains jours, on cherche la
		// reservation de l'emplye (sinon la case reste a "").
		// On itere sur une COPIE de dateCourante, car passeAuLendemain()
		// modifie l'objet : dateCourante elle-meme ne doit pas changer.
		String[][] reserv = new String[30][2];
		PreparedStatement ps = connexion.prepareStatement(
			"SELECT r FROM Reservations_lohubert WHERE e = ? AND d = ?");
		MyDate date = new MyDate(dateCourante);
		for (int i = 0; i < 30; i++) {
			reserv[i][0] = date.toString();
			reserv[i][1] = "";
			ps.setString(1, idEmp);
			ps.setDate(2, date.toSQLDate());
			ResultSet res = ps.executeQuery();
			if (res.next()) {
				reserv[i][1] = res.getString(1);
			}
			res.close();
			date.passeAuLendemain();
		}
		ps.close();
		return reserv;
}

/*************************************************************************
* Si vous avez le temps: requetes de mise a jour
*************************************************************************/

/**
* MAJ: reglement des reservations de l'employe anterieures a la date courante.
* Cette methode a pour effet de supprimer les reservations
* passees de l'employe.
* @throws SQLException si erreur lors de l'execution de la requete SQL.
* @throws ParseException si erreur de format.
*/
public void payer() throws SQLException, ParseException {
		// Supprime les reservations pastes de l'emplye connecte (requete
		// r_payer preparee dans le constructeur), puis valide la transaction.
		r_payer.setString(1, idEmp);
		r_payer.setDate(2, dateCourante.toSQLDate());
		r_payer.executeUpdate();
		connexion.commit();
}

/**
* MAJ: ajout/modification/suppression de reservations.
* Cette methode permet d'ajouter, de modifier ou de supprimer des
* reservations. Ces trois types mises a jour peuvent potentiellement
* etre effectues simultanement.
*
* /!\ ATTENTION /!\
* On ne tente ici qu'UNE SEULE transaction. S'il y a un probleme,
* la transaction ENTIERE est annulee.
* @param insert tableau (a 2 colonnes) des nouvelles reservations.
* Chaque ligne correspond a un couple (date, restaurant) que vous devrez
* ajouter a la base
* @param update tableau (a 2 colonnes) des modifications de reservations.
* Chaque ligne correspond a un couple (date, restaurant)
* @param delete tableau (a 1 colonne) des suppressions de reservations.
* Chaque element correspond a une date pour laquelle il faut supprimer
* la reservation
* @return une chaine de caracteres indiquant un message d'erreur,
* ou NULL si la transaction est correcte
* @throws SQLException si erreur lors de l'execution de la requete SQL
* @throws ParseException si erreur de format
*/
public String majReserv (String[][] insert, String[][] update, String[] delete)
throws SQLException, ParseException {
		try {
			// 1. Verrouillage de la table pour isoler la transaction.
			r_select.executeUpdate("LOCK TABLE Reservations_lohubert IN EXCLUSIVE MODE");

			// 2a. Ajouts : chaque ligne = (date, restaurant) ; l'emplye
			// est toujours l'emplye connecte (idEmp).
			for (String[] ligne : insert) {
				r_insert.setString(1, idEmp);
				r_insert.setDate(2, new MyDate(ligne[0]).toSQLDate());
				r_insert.setString(3, ligne[1]);
				r_insert.executeUpdate();
			}
			// 2b. Modifications : la date identifie la reservation existante,
			// la nouvelle valeur est le restaurant (colonne r).
			for (String[] ligne : update) {
				r_update.setString(1, ligne[1]);
				r_update.setString(2, idEmp);
				r_update.setDate(3, new MyDate(ligne[0]).toSQLDate());
				r_update.executeUpdate();
			}
			// 2c. Suppressions : par date, pour l'emplye connecte.
			for (String date : delete) {
				r_delete.setString(1, idEmp);
				r_delete.setDate(2, new MyDate(date).toSQLDate());
				r_delete.executeUpdate();
			}

			// 3. Verification des contraintes d'integrite (capacite du
			// restaurant, tarif de la categorie de l'emplye). En cas
			// en cas de probleme, on annule TOUTE la transaction.
			String erreur = verifContraintes(insert, update);
			if (erreur != null) {
				connexion.rollback();
				return erreur;
			}
			// 4. Aucune contrainte violee : on confirme la transaction.
			connexion.commit();
			return null;
		} catch (SQLException | ParseException e) {
			// Erreur SQL ou date mal formee : rollback systematique.
			connexion.rollback();
			return "ERREUR : " + e + ". Transaction annulee.";
		}
	}

	/**
	* Verification des contraintes d'integrite pour les couples (date, restaurant)
	* concerns par les ajouts et les modifications.
	* @param insert tableau des ajouts (date, restaurant)
	* @param update tableau des modifications (date, nouveau restaurant)
	* @return un message d'erreur, ou null si les contraintes sont respectees
	* @throws SQLException si erreur lors de l'execution d'une requete SQL
	* @throws ParseException si erreur de format d'une date
	*/
	private String verifContraintes (String[][] insert, String[][] update)
	throws SQLException, ParseException {
		PreparedStatement capacitePs = connexion.prepareStatement(
			"SELECT * FROM Restaurants_lohubert WHERE r = ?");
		PreparedStatement comptagePs = connexion.prepareStatement(
			"SELECT COUNT(*) FROM Reservations_lohubert WHERE r = ? AND d = ?");
		PreparedStatement tarifPs = connexion.prepareStatement(
			"SELECT COUNT(*) FROM Tarifs_lohubert t, Employes_lohubert e "
			+ "WHERE t.r = ? AND t.cat = e.cat AND e.e = ?");
		try {
			for (String[][] tableau : new String[][][] {insert, update}) {
				for (String[] ligne : tableau) {
					String date = ligne[0];
					String resto = ligne[1];
					capacitePs.setString(1, resto);
					ResultSet rc = capacitePs.executeQuery();
					if (!rc.next()) {
						rc.close();
						return "ERREUR : le restaurant " + resto + " n'existe pas.";
					}
					// La capacite est lue dans la 3e colonne de la table
					// Restaurants_lohubert (r, v, capacite).
					int capacite = rc.getInt(3);
					rc.close();
					comptagePs.setString(1, resto);
					comptagePs.setDate(2, new MyDate(date).toSQLDate());
					ResultSet cc = comptagePs.executeQuery();
					cc.next();
					int nb = cc.getInt(1);
					cc.close();
					if (nb > capacite) {
						return "ERREUR : capacite du restaurant " + resto
							+ " depassee le " + date + ".";
					}
					// Contrainte de categorie : il doit exister un tarif pour
					// ce restaurant ET la categorie de l'emplye connecte.
					tarifPs.setString(1, resto);
					tarifPs.setString(2, idEmp);
					ResultSet tc = tarifPs.executeQuery();
					tc.next();
					int nbTarifs = tc.getInt(1);
					tc.close();
					if (nbTarifs == 0) {
						return "ERREUR : aucun tarif pour votre categorie au restaurant "
							+ resto + ".";
					}
				}
			}
			return null;
		} finally {
			capacitePs.close();
			comptagePs.close();
			tarifPs.close();
		}
	}

/**
* MAJ: ajout d'une categorie a un restaurant avec le tarif
* @param cat catégorie (chaine de caracteres).
* @param resto restaurant (chaine de caracteres).
* @param tarifCR tarif associe a la categorie pour ce restaurant (entier).
* @return une chaine de caracteres indiquant un message d'erreur,
* ou NULL si la transaction est correcte
* @throws SQLException si erreur lors de l'execution de la requete SQL
*/
public String addTarif (String cat, String resto, int tarifCR)
throws SQLException, ParseException {
		try {
			// Ordre des parametres de l'INSERT (r, cat, p).
			r_tarifs.setString(1, resto);
			r_tarifs.setString(2, cat);
			r_tarifs.setInt(3, tarifCR);
			r_tarifs.executeUpdate();
			connexion.commit();
			return null;
		} catch (SQLException se) {
			connexion.rollback();
			return "ERREUR: " + se + ". \nLa categorie " + cat + " n a pas ete ajoutee au restaurant " + resto + ".";
		}
	}

/*************************************************************************
* MAIN
*************************************************************************/

/**
* Affichage de l'aide.
* @return la chaine de caracteres d'aide
*/
private static String aide () {
return
"ne : connexion comme autre employe\n"+
"nd : nouvelle date courante\n"+
"resto : liste des restaurants\n"+
"reserv: liste des reservations (pour les 30 prochains jours)\n"+
"conso : liste des reservations anterieures a la date courante\n"+
"total : bilan total des reservations anterieures a la date courante\n"+
"nr : ajout d un nouveau restaurant\n"+
"tarif : ajout d une categorie a un restaurant avec le tarif associe \n"+
"maj : ajouts, modifications et suppressions de reservations futures\n"+
"pay : paiement des reservations anterieures a la date courante\n"+
"q : sortie\n";
}

/**
* Affichage d'un tableau en 1D.
* @param t1 le tableau a afficher
*/
private static void afftab1 (String[] t1) {
for (int i=0; i<t1.length; i++)
System.out.print("| "+t1[i]+" ");
System.out.println("|");
}

/**
* Affichage d'un tableau en 2D.
* @param t2 le tableau a afficher
*/
private static void afftab2 (String[][] t2) {
for (int i=0; i<t2.length; i++) afftab1 (t2[i]);
}

/**
* Acquisition et verification du code employe.
* @param client la connexion a la base de donnees
* @return le code de l'employe
* @throws SQLException si erreur lors de l'execution de la requete SQL
*/
private static String saisieEmp (RestoConnexion client)
throws SQLException {
while (true) {
String code = acquisition ("Code employe");
if (client.verifEmp(code)) return code;
}
}

/**
* Fonction principale du programme.
* @param args
*/
public static void main (String args[]) {
try {
// Connexion
RestoConnexion client =
new RestoConnexion (acquisition ("Utilisateur"),
acquisition ("Mot de passe"));
client.setEmp(saisieEmp(client));
client.setDate (acquisition ("Date courante"));

// Menu
String choix = "";
while(!choix.equals("q")) {
choix = acquisition ("*** MENU (?: aide) ***");
if (choix.equals("?"))
System.out.print(aide());
else if (choix.equals("ne"))
client.setEmp(saisieEmp (client));
else if (choix.equals("nd"))
client.setDate (acquisition ("Date courante"));
else if (choix.equals("resto"))
afftab1 (client.requeteResto());
else if (choix.equals("reserv"))
afftab2(client.requeteReserv());
else if (choix.equals("conso"))
afftab2(client.requeteConso());
else if (choix.equals("total"))
afftab1 (client.requeteTotal());
else if (choix.equals("nr")) {
String nomresto = acquisition("Nom du nouveau restaurant");
String villeresto = acquisition("Ville du nouveau restaurant");
int capresto = Integer.parseInt(acquisition("Capacite du nouveau restaurant"));
String res = client.addResto (nomresto, villeresto, capresto);
System.out.println(res==null? "OK": res);
}
else if (choix.equals("tarif")) {
String cat = acquisition("Categorie");
String resto = acquisition("Restaurant");
int tarifCR = Integer.parseInt(acquisition("Tarif pour cette catégorie dans ce restaurant"));
String res = client.addTarif (cat, resto, tarifCR);
System.out.println(res==null? "OK" : res);
}
else if (choix.equals("maj")) {
int nbins;
try { nbins = Integer.parseInt(acquisition ("nombre d'ajouts")); }
catch (Exception e) { nbins = 0; };
String[][] ins = new String [nbins] [2];
for (int i=0; i<nbins; i++) {
ins [i] [0] = acquisition ("INSERT "+(i+1)+" date");
ins [i] [1] = acquisition ("INSERT "+(i+1)+" resto");
}
int nbmod;
try { nbmod = Integer.parseInt(acquisition ("nombre de modifications")); }
catch (Exception e) { nbmod = 0; };
String[][] mod = new String [nbmod] [2];
for (int i=0; i<nbmod; i++) {
mod [i] [0] = acquisition ("UPDATE "+(i+1)+" date");
mod [i] [1] = acquisition ("UPDATE "+(i+1)+" resto");
}
int nbsup;
try { nbsup = Integer.parseInt(acquisition ("nombre de suppressions")); }
catch (Exception e) { nbsup = 0; };
String[] sup = new String [nbsup];
for (int i=0; i<nbsup; i++)
sup[i] = acquisition ("DELETE "+(i+1)+" date");
String res = client.majReserv (ins, mod, sup);
System.out.println(res==null? "Ok": res);
}
else if (choix.equals("pay")) {
client.payer();
System.out.println("Ok");
}
}
client.terminer();
}
catch (Exception e) {
System.out.println(e);
try{
// Attendre 10 secondes
Thread.sleep(10000);
}catch (InterruptedException e2){
}
}
}
}
