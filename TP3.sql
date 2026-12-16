-- Q1
CREATE TABLE bar_louis
(b INTEGER PRIMARY KEY,
nom varchar(15) NOT NULL,
adresse varchar(25) NOT NULL);

CREATE TABLE sert_louis 
( b INTEGER references bar_louis,
biere varchar(10),
qte INTEGER,
PRIMARY KEY (b,biere));

CREATE TABLE frequente_louis
(buveur varchar(20),
b INTEGER references bar_louis,
PRIMARY KEY (buveur, b));

CREATE TABLE aime_louis
( buveur varchar(20),
biere varchar(10),
PRIMARY KEY (buveur,biere));


-- Q2
INSERT INTO bar_louis VALUES (1, 'Le Louis dOr', 'Orléans'),(2, 'Le Sforzini', 'Montauban'),(3, 'Le PMU', 'Nantes'), (4, 'Le Cheval Blanc', 'Nantes');

INSERT INTO sert_louis VALUES (1, 'Kro', 4), (3, 'Kro', 12), (2, 'Kro', 12), (4, 'Kro', 12), (3, 'IPA', 5),(1, '1664',45),(2, 'La Chouffe', 10);

INSERT INTO frequente_louis VALUES ('Dupont', 1), ('Le Duc', 1), ('Bourbon', 1), ('Lecorsé', 2), ('Faivre', 2), ('Vallée', 2), ('Hombourger', 3), ('Théaudin', 3), ('Passetemps', 4), ('Douaud', 4), ('Bouvier', 4);

INSERT INTO aime_louis VALUES ('Dupont', 'Kro'), ('Le Duc', 'Kro'), ('Faivre', 'La Chouffe'), ('Hombourger', 'Kro'), ('Hombourger', 'IPA'), ('Vallée', 'La Chouffe'), ('Théaudin', 'IPA'), ('Bourbon', '1664'), ('Passetemps', 'Kro'), ('Duaud', 'Kro'), ('Bouvier', 'Kro');

-- Q3
SELECT biere FROM sert_louis S, frequente_louis F WHERE S.b = F.b AND buveur ='Dupont';


SELECT DISTINCT F.buveur FROM frequente_louis F, sert_louis S, aime_louis A WHERE F.b = S.b AND A.buveur = F.buveur AND A.biere = S.biere;

-- Q4
UPDATE bar_louis SET nom = 'Le Rennais' WHERE b = 3;

-- Q5
UPDATE sert_louis SET qte = qte*2 WHERE b = 3;

-- Q6
DELETE FROM sert_louis WHERE b = 2 AND biere NOT IN (SELECT biere FROM aime_louis WHERE buveur = 'Vallée');


-- Q7
GRANT SELECT, INSERT ON bar_louis, sert_louis TO lohubert;

-- Q8
GRANT ALL ON bar_louis, sert_louis, aime_louis, frequente_louis TO lohubert; 

BEGIN;
INSERT INTO frequente_louis VALUES ('Louis', 1);
INSERT INTO aime_louis VALUES ('Louis', '1664');
COMMIT;

-- Q9
-- Essais avec LOCK





