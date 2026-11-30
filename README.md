<div align="center">

# 🎤 Project SEKAI

### Safe Execution and Kernel Allocation Interface

**PT 101 – Platform Technologies · Final Project (Topic 5: Deadlock Avoidance)**
<br>Batangas State University – Alangilan Campus · College of Informatics and Computing Sciences
1st Semester, AY 2026–2027

![Java](https://img.shields.io/badge/Java-11%2B-orange?logo=openjdk&logoColor=white)
![GUI](https://img.shields.io/badge/GUI-Swing-blue)
![Tests](https://img.shields.io/badge/Tests-20%2F20%20passing-brightgreen)

</div>

---

## 📖 About

The **Banker's Algorithm** checks whether a system is in a **safe state**: whether every process can still finish in some order. If one exists, the state is **SAFE**. If not, it is **UNSAFE** and deadlock is possible.

Project SEKAI computes everything from the user's input, with no hard-coded results. It shows the Need and Available values, every `Work` comparison, the `Finish` flags, the safe sequence, and optional resource-request checking. In the GUI, **Akita Neru** narrates each step and **Hatsune Miku** reacts to the verdict.

---

## ✨ Features

- **Safety Algorithm** with a full step-by-step trace
- **Resource-Request Algorithm**: returns `GRANT`, `WAIT`, or `ERROR`
- **Three input modes**: enter any two matrices and the third is computed

  | Mode | Computed |
  |------|----------|
  | Max & Allocation | `Need = Max − Allocation` |
  | Max & Need | `Allocation = Max − Need` |
  | Allocation & Need | `Max = Allocation + Need` |

- Up to **10 processes** and **6 resource types**
- **Input validation**: empty or non-integer cells, negative values, `Allocation > Max`, over-allocated resources, bad requests
- **Narrated explanation** with voice, plus a **Raw Trace** view
- **GUI and console modes** (headless machines use the console automatically)
- **20 built-in test cases**

---

## 📁 Project Structure

```
Project SEKAI/
├── Main.java                  # Entry point (GUI / CLI / test)
├── backend/                   # Logic only, no UI code
│   ├── BankersCore.java       # Parsing, validation, Safety and Request algorithms
│   ├── SimulationReport.java  # Plain-text trace and outcome parsing
│   ├── ExplanationEngine.java # Narration timeline
│   ├── SoundEngine.java       # Voice track and verdict sounds
│   ├── AssetLocator.java      # Finds asset folders
│   └── BackendSelfTest.java   # 20-case test suite
├── frontend/                  # User interface
│   ├── BankersGui.java        # Main Swing window
│   ├── ConsoleCli.java        # Console menu
│   ├── AeroTheme.java         # Colors and custom widgets
│   ├── BannerPanel.java       # Top banner
│   ├── StagePanel.java        # Neru stage
│   ├── NeruModel.java         # OBJ/MTL/PNG renderer for Neru's 3D model
│   └── ChatPanel.java         # Speech bubbles and result cards
├── images/                    # miku_safe.png, miku_unsafe.png, teto_error.gif
├── sounds/                    # safe.wav, unsafe.wav, neru_full.wav, neru_beep_1..5.wav
└── models/                    # akitaneru.obj + textures (see Known Limitations)
```

---

## 🚀 Getting Started

**Requires:** JDK 11 or newer (a desktop display for the GUI; speakers optional).

```bash
git clone https://github.com/25-04942/ProjectSEKAI-PT101-FINALPROJ.git
cd "ProjectSEKAI-PT101-FINALPROJ/Project SEKAI"
javac Main.java
```

| Command | Action |
|---------|--------|
| `java Main` | Launch the **GUI** |
| `java Main --cli` | Launch the **console menu** |
| `java Main --test` | Run the **test suite** |

> Run from the folder containing `Main.java`, `sounds/`, and `images/`.

---

## 🕹️ User Guide

**Inputs:** number of processes (1–10), number of resource types (1–6), Total instances per resource, two of the three matrices (whole non-negative numbers), and optionally a requesting process with its request vector.

**GUI steps**

1. Set **Processes** and **Resource types**, then click **Apply Size**.
2. Fill in **Given Instances (Total)**.
3. Choose a matrix mode and fill in the two matrices. The third is computed live.
4. *(Optional)* Tick **Check request from**, pick the process, and enter the request vector.
5. Click **Run Simulation**.

| Button | Action |
|--------|--------|
| **Run Simulation** | Validate input and start the narration |
| **Apply Size** | Resize the matrices |
| **Load Sample** | Fill in the sample data |
| **Clear** | Reset all cells |
| **Skip ▶▶** | Jump to the end of the narration |
| **Raw Trace** | Show the plain-text trace |
| **♪ Voice** | Turn voice and sound on or off |
| **Exit** | Close the program |

**Console menu:** `1` Enter data · `2` Load sample · `3` Run Safety Algorithm · `4` Check a request · `5` Exit. Enter vectors as space- or comma-separated integers (e.g. `10 5 7`). Processes are numbered from 1.

**Reading the output**

| Section | Meaning |
|---------|---------|
| Allocation / Max / Need | Current holdings, maximum claims, remaining needs |
| Available | `Total − column sums of Allocation` |
| Safety trace | Each `Need ≤ Work ?` check, the `Work` update, and the `Finish` flags |
| **RESULT** | `SAFE STATE` with the safe sequence, or `UNSAFE STATE` |
| **DECISION** | `GRANT`, `WAIT` (with reason), or `ERROR` |

---

## 🧪 Sample Data

**Total** = `10 5 7`

| Process | Allocation | Max | Need |
|:-------:|:----------:|:---:|:----:|
| P1 | 0 1 0 | 7 5 3 | 7 4 3 |
| P2 | 2 0 0 | 3 2 2 | 1 2 2 |
| P3 | 3 0 2 | 9 0 2 | 6 0 0 |
| P4 | 2 1 1 | 2 2 2 | 0 1 1 |
| P5 | 0 0 2 | 4 3 3 | 4 3 1 |

**Available** = `3 3 2` → **SAFE**, sequence **⟨ P2, P4, P1, P3, P5 ⟩**
Request example: **P2 requests `1 0 2`** → **GRANT**

---

## 🧠 How the Algorithm Works

```
Need      = Max − Allocation
Available = Total − (column sums of Allocation)
```

**Safety Algorithm**

1. `Work = Available`, `Finish[i] = False` for all `i`.
2. Find an unfinished `Pi` with `Need[i] ≤ Work`.
3. If found: `Work = Work + Allocation[i]`, `Finish[i] = True`, repeat.
4. If none is found: **SAFE** if all `Finish[i]` are `True`, otherwise **UNSAFE**.

**Resource-Request Algorithm** (`Pi` requests `Request`)

| Step | Check | If it fails |
|:----:|-------|-------------|
| 1 | `Request ≤ Need[i]` | **ERROR**: exceeded maximum claim |
| 2 | `Request ≤ Available` | **WAIT**: resources not available |
| 3 | Pretend to grant: `Available −= Request`, `Allocation[i] += Request`, `Need[i] −= Request` | — |
| 4 | Run the Safety Algorithm on that state | **WAIT**: unsafe, request rolled back |
| ✔ | State is safe | **GRANT** |

---

## ✅ Testing Evidence

```bash
java Main --test      # 20/20 test cases passed
```

| # | Test case | Expected | Actual | Result |
|:-:|-----------|----------|--------|:------:|
| 1 | Sample: Available vector | `[3, 3, 2]` | `[3, 3, 2]` | ✅ |
| 2 | Sample: safety result | `SAFE P2,P4,P1,P3,P5` | `SAFE P2,P4,P1,P3,P5` | ✅ |
| 3 | Unsafe state (Total 10; Allocation 5, 2, 2; Max 10, 4, 9) | `UNSAFE` | `UNSAFE` | ✅ |
| 4 | P2 requests `1 0 2` | `GRANT` | `GRANT` | ✅ |
| 5 | P1 requests `0 2 0` after test 4 | `WAIT` | `WAIT` | ✅ |
| 6 | P2 requests `4 0 0` (more than Need) | `ERROR` | `ERROR` | ✅ |
| 7 | P5 requests `3 3 0` (more than Available) | `WAIT` | `WAIT` | ✅ |
| 8 | Allocation greater than Max | Rejected | Rejected | ✅ |
| 9 | Max & Need given | Allocation = Max − Need | Matches | ✅ |
| 10 | Allocation & Need given | Max = Allocation + Need | Matches | ✅ |

Tests 11–20 cover verdict detection, voice files, and narration timing (see `BackendSelfTest.java`).

---

## 👥 Team and Contributions

**Group:** Quadruple Baka Squad

| # | Character | Member | Role |
|:-:|:-:|-|:-:|
| 1 | <img src="images/miku.png" width="110" alt="Hans as Miku"><br>**Hatsune Miku**| Alcuran, Hans Gearson S.| Project Manager / Fullstack Developer |
| 2 | <img src="images/neru.png" width="110" alt="Angel as Neru"><br>**Akita Neru** | Brin, Angeljohn D. | Backend Developer |
| 3 | <img src="images/teto.png" width="110" alt="Gian as Teto"><br>**Kasane Teto** | Delica, Gian Lei E. | Frontend Developer |
| 4 | <img src="images/gumi.png" width="110" alt="Adrian as Gumi"><br>**GUMI** | Villanueva, Adrian Justine M. |  Frontend Developer |

**Course:** PT 101 – Platform Technologies  
**Instructor:** Mr. Joseph S. Cortez

---

## 📚 References and Disclosure

- Silberschatz, Galvin, Gagne, *Operating System Concepts* (Banker's Algorithm by E. W. Dijkstra)
- Character names and likenesses © Crypton Future Media, Internet Co., Ltd., and their respective creators; used for non-commercial educational purposes
- **Tools and assistance used:**
  - **Claude AI (Anthropic):** helped design the UI of the project.
  - **Google Antigravity:** helped debug and rearrange the code of the project.
  - **Java (JDK) and Swing:** programming language and GUI library
- **Assets:**
  - 3D model of Akita Neru (`models/`): SketchFab ; model by Tigerar1
  - Voice clips (`sounds/`): Voicemod Tuna, Hugging Face
  - Images: emoji.gg, Pinterest
