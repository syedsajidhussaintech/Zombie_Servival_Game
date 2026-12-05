# 🧟 ZOMBIE OUTBREAK: TACTICAL SURVIVAL [JavaFX + DSA Engine]

> **High-Performance 2D Tactical Zombie Survival Game built with JavaFX, featuring Cinematic Lighting, Procedural Audio, Particle Systems, and Real-Time DSA / Algorithm Visualizations.**

---

## 🎯 Project Overview & Kya Kya Implement Huwa Hai

Aap ke request ke mutabiq, is project mein **tamam 8 Data Structures / Algorithms** implement aur visual feature ke tor par integrate kiye gaye hain:

| # | DSA / Algorithm | Game Mein Kya Kaam Karta Hai? | Implementation File |
|---|---|---|---|
| **1** | **Graph** | Bunker map, walkable corridors, rooms aur 8-directional weighted movement edges represent karta hai. | [`GameMap.java`](file:///d:/Zombie_servival_game/src/main/java/com/zombiesurvival/dsa/graph/GameMap.java), [`GraphNode.java`](file:///d:/Zombie_servival_game/src/main/java/com/zombiesurvival/dsa/graph/GraphNode.java) |
| **2** | **BFS (Breadth-First Search)** | Jab gun chalti hai, gunshot ka sound wave interconnected rooms aur doors ke through propagate hota hai aur hearing range ke andar zombies ko alert karta hai. | [`BFSPathfinder.java`](file:///d:/Zombie_servival_game/src/main/java/com/zombiesurvival/dsa/pathfinding/BFSPathfinder.java) |
| **3** | **A\* Pathfinding** | Obstacles (reinforced concrete walls, crates, barricades) ko avoid karte hue player tak shortest optimal path calculate karta hai aur path smoothing ke through natural movement deta hai. | [`AStarPathfinder.java`](file:///d:/Zombie_servival_game/src/main/java/com/zombiesurvival/dsa/pathfinding/AStarPathfinder.java) |
| **4** | **Queue (FIFO)** | Zombie waves ko manage karta hai (`SpawnWaveQueue`). Timed intervals par spawn tasks ko sequence ke sath release karta hai. | [`SpawnWaveQueue.java`](file:///d:/Zombie_servival_game/src/main/java/com/zombiesurvival/dsa/collections/SpawnWaveQueue.java) |
| **5** | **Priority Queue (Max-Heap)** | Ziada khatarnak zombies (Bosses, Fast Runners, low distance hostiles) ko high threat rank deta hai. Is se HUD par red tactical target reticle banta hai aur AI budget optimize hota hai. | [`ThreatPriorityQueue.java`](file:///d:/Zombie_servival_game/src/main/java/com/zombiesurvival/dsa/collections/ThreatPriorityQueue.java) |
| **6** | **HashMap** | $O(1)$ fast lookup ke liye active zombies, active bullets, weapon profiles, aur zombie kill statistics store karta hai. | [`EntityRegistry.java`](file:///d:/Zombie_servival_game/src/main/java/com/zombiesurvival/dsa/registry/EntityRegistry.java) |
| **7** | **Sorting (QuickSort & MergeSort)** | **QuickSort**: Survival scoreboard aur leaderboard scores ko descending order mein rank karta hai.<br>**MergeSort**: Live alive enemies ko threat level aur distance ke mutabiq real-time rank karta hai. | [`ScoreManager.java`](file:///d:/Zombie_servival_game/src/main/java/com/zombiesurvival/dsa/sorting/ScoreManager.java), [`EnemySorter.java`](file:///d:/Zombie_servival_game/src/main/java/com/zombiesurvival/dsa/sorting/EnemySorter.java) |
| **8** | **Collision Detection** | **Spatial Hash Grid** ($O(N)$ partitioning), Circle-Circle, Circle-AABB, aur continuous raycasting taake high-speed bullets zombies ya deewaron se miss na hon. | [`CollisionSystem.java`](file:///d:/Zombie_servival_game/src/main/java/com/zombiesurvival/dsa/collision/CollisionSystem.java), [`SpatialHashGrid.java`](file:///d:/Zombie_servival_game/src/main/java/com/zombiesurvival/dsa/collision/SpatialHashGrid.java), [`Hitbox.java`](file:///d:/Zombie_servival_game/src/main/java/com/zombiesurvival/dsa/collision/Hitbox.java) |

---

## 🎨 Realistic Graphics & Visual Polish Features

1. **Dynamic Flashlight & Raycast Shadow Lighting**:
   - Player ke samnay realistic flashlight cone chamakti hai jo player ke mouse cursor ki direction mein rotate karti hai.
   - Peripheral darkness aur cinematic vignette ambient lighting.
   - `F` dabane se flashlight on/off aur `L` se red laser sight toggle hoti hai.
2. **Procedural Blood Splatters & Persistent Decals**:
   - Zombies ko goli lagne ya marne par directional arterial blood zameen par phailta hai aur ground decals ke tor par zameen par rehta hai.
   - Spitter zombies ka glowing acidic green blood splatter hota hai.
3. **5 Distinct Realistic Zombie Classes**:
   - **Walker**: Standard decayed zombie, shambling arm swing, moderate health.
   - **Runner (Ghoul)**: Bloody red eyes, fast lunging sprint, aggressive posture.
   - **Armored Brute**: Massive muscular mutant with armor plates on back, high HP, heavy damage.
   - **Acid Spitter**: Glowing green acid sacs, door se corrosive acid projectiles shoot karta hai.
   - **Nemesis Boss**: Huge hulking monster, spines on back, ground smash shockwave, massive threat score!
4. **Weapons & Tactical Armory**:
   - **Slot 1**: Glock-19 Tactical Pistol (accurate, fast reload).
   - **Slot 2**: M870 Pump Shotgun (7-pellet spread, heavy knockback).
   - **Slot 3**: M4A1 Assault Rifle (full-auto rapid fire, muzzle flash, brass casing ejection).
   - **Slot 4**: M79 Thumper Grenade Launcher (high explosive 40mm, camera screen shake, AOE blast).
5. **Interactive Environment**:
   - Explosive Red Fuel Barrels: Shoot karne par detonate hokar aas paas ke zombies ko khatam karti hain.
   - Military Supply Crates: Medkit (+40 HP), Armor Vest (+40 Armor), aur Ammo Caches.
6. **Built-in Procedural Audio Synthesizer**:
   - Pure Java standard `javax.sound.sampled` ke zariye real-time gunshot pop, shotgun blast, reload mechanical click, zombie groans, explosion booms synthesize hote hain. Zero missing audio files ka masla!

---

## 🎮 Game Controls

| Key / Mouse | Action |
|---|---|
| **W, A, S, D** | Player tactical movement (diagonal normalized) |
| **Shift** | Sprint (consumes Stamina bar) |
| **Space** | Tactical Dash / Dodge Roll (invulnerability frames) |
| **Mouse Aim** | 360-degree rotation of Player, Weapon, Flashlight & Laser |
| **Left Click** | Shoot weapon / Fire grenade |
| **R** | Reload weapon |
| **1, 2, 3, 4** | Instant weapon swap (Pistol, Shotgun, Rifle, Grenade) |
| **F** | Toggle Flashlight |
| **L** | Toggle Tactical Red Laser Sight |
| **F3** | **TOGGLE DSA INSPECTOR HUD** (Real-time A* paths, BFS sound waves, Priority Queue #1 reticle, Collision hitboxes) |
| **P / ESC** | Pause Game / View QuickSorted Scoreboard & Enemy Table |

---

## 🚀 How to Run the Game

### Method 1: Using the Batch file (Windows)
Double-click:
```bat
run.bat
```

### Method 2: Using PowerShell
PowerShell open karein aur execute karein:
```powershell
.\run.ps1
```

### Method 3: Using Maven
Agar aap IntelliJ ya terminal mein Maven use karna chahte hain:
```bash
mvn compile javafx:run
```

---

## 🧪 Automated Verification Test Suite

Game ke tamam 8 algorithms ko verify karne ke liye test suite banaya gaya hai:
```powershell
$cp = "bin;C:\Users\DELL\.m2\repository\org\openjfx\javafx-base\17.0.8\javafx-base-17.0.8.jar;C:\Users\DELL\.m2\repository\org\openjfx\javafx-graphics\17.0.8\javafx-graphics-17.0.8.jar;C:\Users\DELL\.m2\repository\org\openjfx\javafx-controls\17.0.8\javafx-controls-17.0.8.jar"
& "C:\Program Files\Microsoft\jdk-17.0.15.6-hotspot\bin\java.exe" -ea -cp $cp com.zombiesurvival.DSAVerificationTest
```
Result: **ALL 8 DSA ALGORITHMS VERIFIED SUCCESSFULLY!**

