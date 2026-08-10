# 🚀 FOMO – Social Productivity App

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-purple.svg)](https://kotlinlang.org)
[![Architecture](https://img.shields.io/badge/Architecture-MVVM-blue.svg)](https://developer.android.com/topic/architecture)
[![License](https://img.shields.io/badge/License-MIT-orange.svg)](LICENSE)

> **Turn FOMO (Fear Of Missing Out) into Productive Action.**  
> FOMO adalah aplikasi Android berbasis sosial-produktivitas yang mengubah dorongan sosial menjadi motivasi positif. Alih-alih melakukan *passive scrolling*, pengguna dapat membagikan *progress stories*, melihat aktivitas teman, serta membangun kebiasaan produktif bersama komunitas.

---

## ✨ Fitur Utama

- 📰 **Interactive Home Feed**: Feed dinamis untuk melihat kiriman produktivitas, berinteraksi (like, komentar, share), dan memfilter konten berdasarkan kategori.
- ⏱️ **Progress Stories**: Modul cerita singkat untuk membagikan progres harian dan pencapaian milestone secara *real-time*.
- 🔐 **Seamless Authentication**: Sistem login yang aman dan intuitif.
- 🎨 **Minimalist & Modern UI**: Desain antarmuka bersih dengan dukungan *Light* & *Dark Mode*, mengacu pada standar komponen Material Design.
- 📡 **Network Status & Reactive State**: Manajemen state UI responsif (`HomeFeedUiState`) serta deteksi status jaringan secara otomatis.

---

## 🛠️ Tech Stack & Arsitektur

Aplikasi ini dibangun menggunakan praktik terbaik pengembangan Android modern (*Modern Android Development*):

* **Bahasa**: [Kotlin](https://kotlinlang.org/)
* **Arsitektur**: MVVM (Model-View-ViewModel) + Repository Pattern
* **UI & Layout**: Android XML, ViewBinding, Material Components, Navigation Component
* **Asynchronous & State**: Kotlin Coroutines, Flow / StateFlow / LiveData
* **Build System**: Gradle dengan Kotlin DSL (`.gradle.kts`)

---

## 📂 Struktur Proyek

```text
com.fomo.app
├── FomoApplication.kt
├── LoginActivity.kt
├── MainActivity.kt
├── data/
│   ├── model/         # Data class (e.g., Post)
│   └── repository/    # PostRepository & data sources
├── ui/
│   └── home/          # HomeFeedFragment, HomeFeedViewModel, Adapters
└── util/              # NetworkUtils & Helper classes
