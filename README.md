# Classical AI Visualizer

A JavaFX desktop laboratory for understanding classical AI. Ten vertical tabs
combine interactive controls, inspectable results, and original implementations
with **AIMA-Java 3.0.0**.

| Tab | Working demonstration | Visualization |
| --- | --- | --- |
| Search | Original BFS and Manhattan A*, plus AIMA BFS on the same editable maze | Grid, expansion playback, step control, shortest route |
| Logic | Original truth-table enumeration using AIMA parsing/model evaluation, compared with AIMA TT-ENTAILS | Truth table with explicit counterexamples |
| Probability | Original Bayes rule compared with AIMA exact Bayesian-network enumeration | Prior/posterior bar chart and editable model probabilities |
| Reinforcement learning | Original epsilon-greedy tabular Q-learning | Policy/value grid, greedy route, episode-return line chart |
| Expert systems | Original positive-rule forward chaining | Selectable facts, rule base, ordered explanation trace |
| Decision trees | Original numeric binary CART with weighted Gini splits | Sample scatter chart, decision map, inspectable tree diagram |
| Random forests | Original bootstrapped CART ensemble with random features and majority voting | Ensemble probability map, scatter chart, individual tree diagrams |
| Recommender systems | Original user-based collaborative filtering with shared-item cosine similarity | Editable ratings matrix, ranked predictions, neighbor explanations |
| SVM | Original linear soft-margin SVM using primal subgradient optimization | Sample scatter chart, separator/margin map, objective curve |
| Clustering | Original k-means++ initialization and Lloyd iteration | Cluster/centroid scatter chart, step-by-step trace, SSE curve |

## Run

Install **JDK 21 or newer** and **Maven 3.9+**. A graphical desktop is required;
Linux also needs GTK 3. From the repository root on Windows:

```powershell
mvn -f old-ai\pom.xml javafx:run
```

On Linux/macOS, use `mvn -f old-ai/pom.xml javafx:run`.
Dependencies are downloaded from Maven Central; the demonstrations need no
network access afterward. Training runs off the JavaFX application thread.

## Screenshots

### Search

![Search tab with an editable maze and route visualization](img/Search.PNG)

### Logic

![Logic tab with propositional entailment and a truth table](img/Logic.PNG)

### Probability

![Probability tab with Bayesian belief updates](img/Bayesian.PNG)

### Reinforcement learning

![Reinforcement learning tab with Q-learning policy and learning curve](img/QLearning.PNG)

### Expert systems

![Expert systems tab with facts, rules and inference explanations](img/ExpertSystem.PNG)

### Decision trees

![Decision trees tab with classification results and tree visualization](img/DecisionTree.PNG)

### Random forests

![Random forests tab with ensemble predictions and individual trees](img/RandomForest.PNG)

### Recommender systems

![Recommender systems tab with editable ratings and recommendations](img/RecommenderSystem.PNG)

### SVM

![SVM tab with a linear separator, margin and optimization curve](img/SVM.PNG)

### Clustering

![Clustering tab with cluster assignments, centroids and iteration trace](img/Clustering.PNG)

## Build and verify

```powershell
mvn -f old-ai\pom.xml clean verify
mvn -f old-ai\pom.xml verify "-Djavafx.smoke=true" "-Dprism.order=sw"
mvn -f old-ai\pom.xml -Prelease package
java -jar old-ai\target\old-ai-0.0.1-SNAPSHOT-all.jar
```

Desktop smoke tests are opt-in locally. They render every tab, run every
demonstration, and inspect the results. On headless Linux run them through
`xvfb-run -a mvn -f old-ai/pom.xml verify -Djavafx.smoke=true -Dprism.order=sw`.
Coverage reports are generated under `old-ai/target/site/jacoco`.
Release JARs include JavaFX native libraries for **the build machine's platform**;
they are not universal JARs and do not bundle a JRE.

## Structure and CI

The layout follows [nn-approximations](https://github.com/TalaatHarb/nn-approximations):
a nested Maven application, `net.talaatharb` packages, separated algorithms and UI,
JUnit 5, JaCoCo, and a plain launcher for shaded desktop JARs.

```text
old-ai/
  pom.xml
  src/main/java/net/talaatharb/ai/
    algorithms/              # UI-independent implementations and AIMA adapters
    ui/                      # JavaFX controls, charts and custom diagrams
    VisualizationLauncher.java
  src/test/java/net/talaatharb/ai/
    algorithms/
    ui/
.github/workflows/
  maven.yml                  # Linux, Windows and macOS verification + desktop smoke
  release.yml                # vX.Y.Z tags: verified per-platform JARs and checksums
```

Pull requests and pushes to `develop`, `master`, or `main` run the three-platform
build, tests, and coverage reporting on `ubuntu-24.04`, `windows-2022`, and
`macos-15` (ARM64). Both workflows use checkout v7 to detect this repository's
SHA-256 object format; older checkout versions initialize SHA-1 repositories.
A tag such as `v0.1.0` builds all platforms
before publishing a GitHub release; `v0.1.0-rc.1` creates a prerelease.
Releases also include the corresponding OpenJFX source archive with its native
code, build scripts, and third-party notices.

## Educational scope and references

Examples are deliberately bounded and reproducible. Search uses four-way,
unit-cost movement. Logic supports up to 10 propositional symbols, not first-order
logic; inconsistent knowledge bases explicitly report vacuous entailment.
Probability currently demonstrates a two-node fault/alarm network. Expert-system
facts are positive observations; absent facts are unknown, not negated.
Q-learning uses a small deterministic grid, with a 200-step episode limit.
Tree/forest classification uses synthetic two-feature noisy XOR data and reports
accuracy on a separate held-out dataset. Collaborative filtering uses ratings
from 1 to 5 (0 means missing), at least two shared ratings, and no cold-start
fallback. SVM is a linear binary classifier with approximate full-batch primal
optimization, not a kernel or exact dual solver. K-means uses synthetic unlabeled
point clouds, exposes initialization and every iteration, and retains centroids
for empty clusters. These are educational implementations, not production
diagnostic or ML systems.

JavaFX's built-in **BarChart, LineChart and ScatterChart** are used wherever
suitable. Custom Canvas views are reserved for search grids, policies, decision
maps and tree topology. No 3D rendering is required for these initial examples;
the [Oracle JavaFX 3D guide](https://docs.oracle.com/javase/8/javafx/graphics-tutorial/javafx-3d-graphics.htm)
is a reference for future genuinely three-dimensional scenarios.

Conceptual references: Russell and Norvig's *Artificial Intelligence: A Modern
Approach* (search, propositional inference, Bayesian reasoning, reinforcement
learning and learning from examples), and
[AIMA-Java](https://github.com/aimacode/aima-java). No book content is reproduced.
The project retains its Apache-2.0 license; AIMA-Java is MIT-licensed and OpenJFX
is GPLv2 with the Classpath Exception. Runtime license texts and source references
are included under `META-INF` in release JARs.
