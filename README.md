# TaskFlow

**TaskFlow** est une application Android de gestion de projets et de tâches conçue pour aider les étudiants à organiser leur travail de manière simple et visuelle.

Projet réalisé dans le cadre du cours de **Développement mobile** (GLSI3, TP10), en Kotlin, avec une base de données locale Room et l'architecture MVVM.

## Fonctionnalités

- **Comptes utilisateurs** : création de compte, connexion, profil et déconnexion. Chaque utilisateur ne voit que ses propres projets.
- **Projets** : création, modification, suppression et partage, avec une couleur par projet et une barre de progression.
- **Tâches** : titre, description, priorité (faible, moyenne, haute), date limite et statut (À faire, En cours, Terminé), avec sous-tâches.
- **Calendrier** : vue mensuelle et liste des tâches du jour sélectionné.
- **Mode Focus** : minuteur Pomodoro lié à une tâche, avec sauvegarde des sessions.
- **Examens et matières** : matières, examens à venir avec décompte, notes et moyenne générale.
- **Statistiques** : nombre de projets et de tâches, taux de complétion, tâches en retard, temps de focus et productivité sur 7 jours.
- **Rappels** : notifications avant les échéances (WorkManager).
- **Paramètres** : mode sombre, activation des rappels, export et import des données au format JSON.

## Technologies

| Outil | Rôle |
|---|---|
| Kotlin | Langage de l'application |
| XML + ViewBinding | Interfaces et accès aux vues |
| Material Components | Cartes, onglets, barre de navigation, dialogues |
| Room (KSP) | Base de données locale |
| Coroutines et Flow | Accès asynchrone et mise à jour automatique des listes |
| ViewModel | Logique des écrans |
| WorkManager | Rappels de tâches |
| Gradle (AGP 9.4.1) | Compilation |

## Architecture

L'application suit le modèle **MVVM** : la vue (activités et fragments) appelle le ViewModel, qui utilise les DAO de Room. Les listes sont renvoyées sous forme de `Flow`, ce qui met l'écran à jour automatiquement.

```
app/src/main/java/com/fsm/taskflow/
├── SplashActivity, LoginActivity, RegisterActivity   # démarrage et authentification
├── MainActivity                                      # écran principal et barre d'onglets
├── ProjectDetailActivity, ProfileActivity            # détail d'un projet, profil
├── data/        # entités Room, DAO et AppDatabase
│                #   Project, Task, Subtask, User, Subject, Exam, FocusSession
├── ui/          # fragments (Projets, Calendrier, Focus, Examens,
│                #   Statistiques, Paramètres) et adaptateurs
├── viewmodel/   # ProjectViewModel, TaskViewModel, StatisticsViewModel
├── worker/      # TaskReminderWorker (rappels)
└── util/        # PasswordUtils
```

## Installation et lancement

**Prérequis** : Android Studio récent, JDK 17 ou supérieur, un émulateur ou un téléphone Android 8.1 (API 27) ou plus.

1. Cloner le dépôt :
   ```
   git clone https://github.com/sarra6/TaskFlow.git
   ```
2. Ouvrir le dossier dans Android Studio (*File > Open*) et attendre la fin de la synchronisation Gradle.
3. Choisir un appareil et cliquer sur le bouton **Run**.

### Fichier `google-services.json`

Ce fichier n'est pas versionné (il figure dans `.gitignore`). Si le projet en a besoin pour l'authentification, placer son propre fichier dans le dossier racine ou `app/`, selon la configuration du projet.

## Générer l'APK

Dans Android Studio : **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
Le fichier se trouve dans `app/build/outputs/apk/debug/app-debug.apk`.

Un APK prêt à installer est aussi disponible dans l'onglet **Releases** du dépôt.

