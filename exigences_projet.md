# Exigences du Projet Java

## Titre du Projet
PROJET3 : Développer une application lourde en Java

## Objectif Général
Développer une application lourde en Java capable d'alimenter une base de données distante via des sockets.

## Base de Données
*   **Type de base de données possible :** MySQL ou PostgreSQL.
*   **Table requise :** `CLIENT`.
*   **Champs de la table `CLIENT` :** `n°client`, `nom`, `adresse`, `solde`.
*   **Affichage des données :** Dans un tableau `JTABLE`.

## Modes de Fonctionnement de l'Application
L'application doit fonctionner en deux modes distincts :

### 1. Mode Connecté
*   **Description :** Une connexion directe est établie et maintenue entre le client et le serveur.

### 2. Mode Déconnecté
*   **Description :** Les données sont temporairement stockées localement sur le client dans un fichier XML.
*   **Mécanisme d'envoi :** Le fichier XML sera envoyé ultérieurement (envoi différé) au serveur lorsque la connexion réseau sera rétablie.
*   **Gestion des fichiers XML :** En cas de succès de l'envoi, le fichier XML sera immédiatement supprimé de la liste des fichiers en attente.

## Notifications et Gestion des Erreurs
*   **Mises à jour (ajout, suppression, modification) :** Si une opération de mise à jour réussit, le serveur doit renvoyer une notification spécifique au client :
    *   `« Enregistrement ajouté »`
    *   `« Enregistrement modifié »`
    *   `« Enregistrement supprimé »`
*   **Échec des opérations :** Si une opération échoue, le serveur doit renvoyer le message `« Opération échouée »`.

## Surveillance Réseau
*   **Fonctionnalité :** L'application doit être capable de détecter si le réseau fonctionne correctement ou non.
*   **Implémentation :** Cette surveillance doit être gérée par un thread dédié (témoin réseau).
