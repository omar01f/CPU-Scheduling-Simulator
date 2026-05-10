# 🖥️ CPU Scheduling Simulator

## 📖 Project Description

This project is a Java-based graphical user interface (GUI) application designed to simulate and compare CPU Scheduling Algorithms. The simulator specifically focuses on comparing two algorithms in a **Preemptive** environment:

1. **Shortest Job First (SJF)**
2. **Priority Scheduling**

The application calculates and displays key performance metrics for each algorithm, generates visual Gantt charts to track process execution, and provides a comprehensive analytical summary to determine the optimal algorithm and detect potential starvation risks.

---

## ✨ Key Features

* **Interactive GUI:** A modern, user-friendly interface built with Java Swing for easy data entry and validation.
* **Gantt Chart Visualization:** Accurate and color-coded visual representation of process execution sequences, including start and end times.
* **Performance Metrics Calculation:** Automated calculation of:

  * Waiting Time (WT)
  * Turnaround Time (TAT)
  * Response Time (RT)
* **Comparison & Analysis:** Smart comparison between SJF and Priority Scheduling, including starvation detection.
* **Built-in Test Scenarios:** Three predefined sample test cases for quick evaluation.

---

## 📁 Repository Structure

```text id="c2w9hp"
CPU-Scheduling-Simulator/
│
├── .idea/               # IntelliJ IDEA configuration files
├── out/                 # Compiled output files
├── screenshots/         # Application screenshots and Gantt chart outputs
├── src/                 # Source code files
├── test_cases/          # Sample test cases and documentation
│
├── .gitignore           # Ignored files configuration
├── OS_V.2.iml           # IntelliJ project file
└── README.md            # Project documentation
```


## 🧪 Sample Test Cases

### Test Case 1 — Mixed Arrival Times

| Process | Arrival Time | Burst Time | Priority |
| ------- | ------------ | ---------- | -------- |
| P1      | 0            | 7          | 3        |
| P2      | 2            | 4          | 1        |
| P3      | 4            | 1          | 4        |
| P4      | 5            | 4          | 2        |
| P5      | 7            | 2          | 2        |

**Purpose:**
Tests both algorithms with different arrival times and priorities to observe preemption behavior and scheduling fairness.

---

### Test Case 2 — High Priority Interruption

| Process | Arrival Time | Burst Time | Priority |
| ------- | ------------ | ---------- | -------- |
| P1      | 0            | 10         | 1        |
| P2      | 1            | 2          | 4        |
| P3      | 2            | 6          | 2        |
| P4      | 3            | 1          | 5        |
| P5      | 4            | 8          | 1        |

**Purpose:**
Demonstrates how Priority Scheduling favors urgent processes, while SJF focuses on shorter burst times.

---

### Test Case 3 — Simultaneous Arrival

| Process | Arrival Time | Burst Time | Priority |
| ------- | ------------ | ---------- | -------- |
| P1      | 0            | 3          | 1        |
| P2      | 0            | 2          | 1        |
| P3      | 0            | 9          | 4        |
| P4      | 0            | 4          | 2        |
| P5      | 0            | 1          | 1        |

**Purpose:**
Evaluates scheduler behavior when all processes arrive at the same time and checks tie-breaking conditions.

---

## ▶️ Run Instructions

### Requirements

* Java JDK 8 or later
* Any Java IDE such as IntelliJ IDEA, Eclipse, or NetBeans

### Compile the Program

```bash
javac SchedulingSimulator.java
```

### Run the Application

```bash
java SchedulingSimulator
```

---

## 👥 Team Members

| No. | Student Name                       | Student ID |
| :-: | ---------------------------------- | ---------- |

                                                                                                                                                                                                                  |  1  | عمر ابوعبيده ابن الجراح عبد الفتاح | 20240621   |

                                                                                                                                                                                                                  |  2  | بدر عمرو يحيي مصطفي بدر            | 20240196   |

                                                                                                                                                                                                                  |  3  | أحمد علي محمد علي محمد             | 20240063   |

                                                                                                                                                                                                                  |  4  | معاذ ابراهيم محمود ابوالهدى        | 20240982   |

                                                                                                                                                                                                                  |  5  | محمد احمد محمد محمد عطيه           | 20240793   |

                                                                                                                                                                                                                  |  6  | كريم سعيد ذكي عبدربه               | 20240709   |
                                                                                                                                                                                                                  |  7  | كريم صبحي محمد                   | 20240710   |

---

## 📌 Notes

* Lower priority number indicates higher priority.
* Both scheduling algorithms are implemented as **Preemptive**.
* Tie-breaking order:

  1. Earlier Arrival Time
  2. Alphabetical Process ID
* Starvation may occur in Priority Scheduling for low-priority processes.
