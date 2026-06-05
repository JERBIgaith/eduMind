# EduMind AI 🎓

**Tuteur Personnel Intelligent avec IA Générative**

Application desktop JavaFX qui utilise l'API Google Gemini pour fournir un tuteur personnel intelligent aux étudiants.

![Java](https://img.shields.io/badge/Java-17-orange)
![JavaFX](https://img.shields.io/badge/JavaFX-21-blue)
![MySQL](https://img.shields.io/badge/MySQL-8.3-blue)
![License](https://img.shields.io/badge/License-MIT-green)

## 📋 Fonctionnalités

- 📚 **Gestion de cours** : Import de cours depuis PDF, création manuelle
- 🤖 **Résumés IA** : Génération automatique de résumés structurés
- ❓ **Quiz adaptatifs** : 10 QCM avec 3 niveaux de difficulté (Facile, Moyen, Difficile)
- 📝 **Examens simulés** : Examens complets avec QCM et Vrai/Faux, chronomètre et correction automatique
- 📓 **Prise de notes** : Notes organisées par cours avec sauvegarde automatique
- 📅 **Planification d'étude** : Calendrier de sessions d'étude avec suivi de complétion
- 📊 **Tableau de bord** : Statistiques de progression avec graphiques (JFreeChart)

## 🛠️ Technologies utilisées

- **Java 17**
- **JavaFX 21** - Interface graphique moderne
- **MySQL 8.3** - Base de données relationnelle
- **Google Gemini API** - IA générative (tier gratuit)
- **Apache PDFBox 3.0** - Extraction de texte depuis PDF
- **JFreeChart 1.5** - Visualisation de données
- **Maven** - Gestion de dépendances

## 📦 Installation

### Prérequis

- Java 17 ou supérieur
- MySQL 8.3 ou supérieur
- Maven 3.9+
- Clé API Google Gemini (gratuite)

### Étapes d'installation

1. **Cloner le repository**
```bash
git clone https://github.com/VOTRE_USERNAME/EduMind_AI.git
cd EduMind_AI
```

2. **Créer la base de données MySQL**
```sql
CREATE DATABASE edumind_db;
```

3. **Configurer l'API Gemini**
   - Allez sur https://aistudio.google.com/app/apikey
   - Créez une clé API gratuite
   - Ouvrez `src/main/resources/config.properties`
   - Remplacez `YOUR_GEMINI_API_KEY_HERE` par votre clé

4. **Configurer la base de données**
   
   Éditez `src/main/resources/config.properties` :
```properties
db.url=jdbc:mysql://localhost:3306/edumind_db
db.user=root
db.password=VOTRE_MOT_DE_PASSE
gemini.api.key=VOTRE_CLE_API_GEMINI
```

5. **Compiler et lancer**
```bash
mvn clean install
mvn javafx:run
```

## 🚀 Utilisation

1. **Importer un cours** : Panneau "Cours" → Bouton "Importer PDF"
2. **Générer un résumé** : Sélectionner un cours → "Générer Résumé"
3. **Passer un quiz** : Panneau "Quiz" → Choisir cours et difficulté → "Générer"
4. **Passer un examen** : Panneau "Exam" → Choisir cours → "Générer Examen"
5. **Prendre des notes** : Panneau "Notes" → Sélectionner cours → Éditer
6. **Planifier l'étude** : Panneau "Planning" → "Ajouter Session"
7. **Voir les statistiques** : Panneau "Dashboard"

## 📁 Structure du projet

```
EduMind_AI/
├── src/main/java/org/example/edumind_ai/
│   ├── MainApp.java                    # Point d'entrée
│   ├── AppState.java                   # État global (Singleton)
│   ├── ai/
│   │   ├── ClaudeClient.java          # Client API Gemini
│   │   ├── PromptBuilder.java         # Construction des prompts
│   │   └── ResponseParser.java        # Parsing des réponses JSON
│   ├── data/
│   │   ├── DatabaseManager.java       # Gestion BDD (DAO)
│   │   ├── Course.java                # Modèle Cours
│   │   ├── QuizResult.java            # Modèle Résultat Quiz
│   │   ├── ExamResult.java            # Modèle Résultat Examen
│   │   ├── Note.java                  # Modèle Note
│   │   └── StudyPlan.java             # Modèle Planning
│   ├── ui/
│   │   ├── MainWindowController.java  # Contrôleur principal
│   │   ├── DashboardController.java   # Tableau de bord
│   │   ├── CourseController.java      # Gestion cours
│   │   ├── QuizController.java        # Quiz
│   │   ├── ExamController.java        # Examens
│   │   ├── NotesController.java       # Notes
│   │   └── PlanningController.java    # Planning
│   └── utils/
│       ├── PDFImporter.java           # Import PDF
│       └── ChartFactory.java          # Création graphiques
├── src/main/resources/
│   ├── config.properties              # Configuration
│   ├── fxml/                          # Fichiers FXML (vues)
│   └── styles/
│       └── app.css                    # Styles CSS
├── pom.xml                            # Configuration Maven
└── README.md
```

## 🎨 Architecture

- **Pattern MVC** : Séparation Modèle-Vue-Contrôleur
- **Pattern Singleton** : AppState pour l'état global
- **Pattern DAO** : DatabaseManager pour l'accès aux données
- **FXML** : Définition déclarative des interfaces
- **CSS** : Personnalisation du style

## 🗄️ Schéma de base de données

```
courses (id, title, subject, content_text, created_at)
  ├── summaries (id, course_id, summary_json)
  ├── quiz_results (id, course_id, score, total, difficulty, date)
  ├── exam_results (id, course_id, score, total, duration_minutes, date)
  ├── notes (id, course_id, content, updated_at)
  └── study_plan (id, course_id, planned_date, duration_minutes, completed, focus)
```

## 🤝 Contribution

Les contributions sont les bienvenues ! N'hésitez pas à :
1. Fork le projet
2. Créer une branche (`git checkout -b feature/AmazingFeature`)
3. Commit vos changements (`git commit -m 'Add AmazingFeature'`)
4. Push vers la branche (`git push origin feature/AmazingFeature`)
5. Ouvrir une Pull Request

## 📝 License

Ce projet est sous licence MIT. Voir le fichier `LICENSE` pour plus de détails.

## 👤 Auteur

**GAYTH**

- GitHub: [@VOTRE_USERNAME](https://github.com/VOTRE_USERNAME)

## 🙏 Remerciements

- Google Gemini pour l'API gratuite
- Apache PDFBox pour l'extraction PDF
- JFreeChart pour les graphiques
- La communauté JavaFX

## 📸 Screenshots

*(Ajoutez des captures d'écran de votre application ici)*

## 🐛 Problèmes connus

- Limitation du tier gratuit Gemini : 60 requêtes/minute
- Troncature du contenu des cours à 3000 caractères
- Support PDF limité au texte (pas d'images/formules)

## 🔮 Améliorations futures

- [ ] Multi-utilisateurs avec authentification
- [ ] Synchronisation cloud
- [ ] Mode hors-ligne
- [ ] Export PDF des rapports
- [ ] Gamification (badges, niveaux)
- [ ] Reconnaissance d'images (formules mathématiques)
- [ ] Synthèse vocale
- [ ] Tests unitaires (JUnit)

---

⭐ **Si ce projet vous a aidé, n'hésitez pas à lui donner une étoile !**
