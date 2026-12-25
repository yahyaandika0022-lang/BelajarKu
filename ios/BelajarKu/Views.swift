import SwiftUI

struct StudyView: View {
    @EnvironmentObject var store: BelajarStore
    @State private var editing: Entry?
    private var sessions: [Entry] { store.entries.filter { $0.kind == .study } }
    private var todayMinutes: Int {
        sessions.filter { Calendar.current.isDateInToday($0.date) }.reduce(0) { $0 + $1.minutes }
    }
    private func newSession(minutes: Int = 30) {
        var entry = Entry(kind: .study)
        entry.minutes = minutes
        editing = entry
    }
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text(store.t("Today's progress", "Progres hari ini")).foregroundStyle(Theme.muted)
                Panel {
                    Text("\(todayMinutes) / \(store.goal) min").font(.title2.bold())
                    ProgressView(value: min(1, Double(todayMinutes) / Double(max(1, store.goal))))
                        .tint(Theme.ink)
                }
                if store.timerStart != nil || store.timerElapsed > 0 {
                    Panel {
                        TimelineView(.periodic(from: .now, by: 1)) { context in
                            let seconds = Int(store.elapsed(at: context.date))
                            Text(String(format: "%02d:%02d", seconds / 60, seconds % 60))
                                .font(.system(size: 30, weight: .bold, design: .monospaced))
                                .frame(maxWidth: .infinity)
                        }
                        ActionButton(title: store.timerStart != nil ? store.t("Pause", "Jeda") : store.t("Resume", "Lanjut"), primary: false) {
                            store.toggleTimer()
                        }
                        ActionButton(title: "Stop") { newSession(minutes: store.stopTimer()) }
                    }
                } else {
                    ActionButton(title: store.t("Start Timer", "Mulai Timer")) { store.toggleTimer() }
                }
                ActionButton(title: store.t("+ New Session", "+ Sesi Baru"), primary: false) { newSession() }
                ActionButton(title: store.dayOff.map { Calendar.current.isDateInToday($0) } == true
                             ? store.t("Undo Day Off", "Batalkan Libur") : "Day Off", primary: false) {
                    store.dayOff = store.dayOff.map { Calendar.current.isDateInToday($0) } == true ? nil : Date()
                }
                Text(store.t("Weekly Progress", "Progres Mingguan")).font(.title3.bold()).padding(.top, 8)
                let days = store.weeklyDays()
                let minutes = days.map { day in
                    sessions.filter { Calendar.current.isDate($0.date, inSameDayAs: day) }.reduce(0) { $0 + $1.minutes }
                }
                Panel {
                    HStack(alignment: .bottom, spacing: 8) {
                        ForEach(Array(days.enumerated()), id: \.offset) { index, day in
                            VStack(spacing: 5) {
                                Spacer(minLength: 0)
                                RoundedRectangle(cornerRadius: 4).fill(Theme.ink)
                                    .frame(width: 18, height: max(3, 70 * CGFloat(minutes[index]) / CGFloat(max(60, minutes.max() ?? 60))))
                                Text(store.dateLabel(day, format: "EEE")).font(.caption2).foregroundStyle(Theme.muted)
                            }.frame(maxWidth: .infinity)
                        }
                    }.frame(height: 100)
                    Text(store.t("Weekly Summary", "Rangkuman Mingguan")).font(.headline)
                    ForEach(sessions.filter { entry in days.contains { Calendar.current.isDate($0, inSameDayAs: entry.date) } }) { entry in
                        Text("\(entry.name) · \(entry.text)").font(.subheadline).foregroundStyle(Theme.muted)
                    }
                }
                Text(store.t("History", "Riwayat")).font(.title3.bold()).padding(.top, 8)
                if sessions.isEmpty { Text(store.t("No sessions yet.", "Belum ada sesi.")).foregroundStyle(Theme.muted) }
                ForEach(sessions.sorted { $0.date > $1.date }) { entry in
                    Button { editing = entry } label: {
                        Panel {
                            Text(entry.name).font(.headline).foregroundStyle(Theme.ink)
                            Text("\(store.dateLabel(entry.date)) · \(entry.minutes) min · \(entry.teacher)")
                                .font(.subheadline).foregroundStyle(Theme.muted)
                        }
                    }.buttonStyle(.plain)
                }
            }.padding(20)
        }
        .background(Theme.paper)
        .navigationTitle(store.t("Learning Tracker", "Pelacak Belajar"))
        .navigationBarTitleDisplayMode(.inline)
        .sheet(item: $editing) { EntryEditor(initial: $0) }
    }
}

struct CollectionView: View {
    @EnvironmentObject var store: BelajarStore
    let kind: EntryKind
    @State private var editing: Entry?
    @State private var query = ""
    @State private var calendar = false
    @State private var selectedDate = Date()
    @State private var favorites = false
    @State private var sortPriority = false
    private var journal: Bool { kind == .journal }
    private var items: [Entry] {
        store.entries.filter {
            $0.kind == kind && (query.isEmpty || ($0.name + " " + $0.text + " " + $0.category).localizedCaseInsensitiveContains(query))
                && (!calendar || Calendar.current.isDate($0.date, inSameDayAs: selectedDate))
                && (!favorites || $0.favorite)
        }.sorted {
            if !journal && sortPriority {
                let rank = ["High": 3, "Medium": 2, "Low": 1]
                let a = rank[$0.priority, default: 0], b = rank[$1.priority, default: 0]
                if a != b { return a > b }
            }
            return $0.date > $1.date
        }
    }
    private func card(_ entry: Entry) -> some View {
        Button { editing = entry } label: {
            Panel {
                HStack {
                    Text(entry.name).font(.headline).foregroundStyle(Theme.ink)
                    Spacer()
                    Text(journal ? entry.mood + (entry.favorite ? " ★" : "") : entry.priority)
                        .font(.subheadline).foregroundStyle(Theme.muted)
                }
                Text(store.dateLabel(entry.date) + (journal ? "" : " · " + entry.status))
                    .font(.subheadline).foregroundStyle(Theme.muted)
                if !entry.text.isEmpty { Text(entry.text).font(.subheadline).lineLimit(2).foregroundStyle(Theme.muted) }
            }
        }.buttonStyle(.plain)
    }
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                ActionButton(title: journal ? store.t("+ Write Entry", "+ Tulis Jurnal") : store.t("+ New Task", "+ Tugas Baru")) {
                    editing = Entry(kind: kind)
                }
                Picker("", selection: $calendar) {
                    Text(store.t("List", "Daftar")).tag(false)
                    Text(store.t("Calendar", "Kalender")).tag(true)
                }.pickerStyle(.segmented)
                if calendar {
                    DatePicker("", selection: $selectedDate, displayedComponents: .date)
                        .datePickerStyle(.graphical).labelsHidden()
                }
                TextField(store.t("Search", "Cari"), text: $query).textFieldStyle(.roundedBorder)
                if journal {
                    ActionButton(title: favorites ? store.t("All entries", "Semua jurnal") : store.t("Favorites", "Favorit"), primary: false) {
                        favorites.toggle()
                    }
                } else {
                    Picker(store.t("Sort", "Urutkan"), selection: $sortPriority) {
                        Text(store.t("Date", "Tanggal")).tag(false)
                        Text(store.t("Priority", "Prioritas")).tag(true)
                    }.pickerStyle(.segmented)
                }
                if items.isEmpty { Text(store.t("No entries yet.", "Belum ada catatan.")).foregroundStyle(Theme.muted) }
                if journal {
                    ForEach(items) { card($0) }
                } else {
                    Text(store.t("Active Tasks", "Tugas Aktif")).font(.title3.bold())
                    ForEach(items.filter { $0.status != "Completed" }) { entry in
                        card(entry)
                        ActionButton(title: store.t("Complete", "Selesaikan"), primary: false) {
                            var updated = entry; updated.status = "Completed"; store.upsert(updated)
                        }
                    }
                    Text(store.t("Completed", "Selesai")).font(.title3.bold())
                    ForEach(items.filter { $0.status == "Completed" }) { card($0) }
                }
            }.padding(20)
        }.background(Theme.paper)
            .navigationTitle(journal ? store.t("Daily Journal", "Jurnal Harian") : store.t("To-Do", "Tugas"))
            .navigationBarTitleDisplayMode(.inline)
            .sheet(item: $editing) { EntryEditor(initial: $0) }
    }
}

struct ChoiceControl: View {
    @EnvironmentObject var store: BelajarStore
    let title: String
    @Binding var value: String
    let options: [String]
    @State private var showing = false
    private func display(_ value: String) -> String {
        switch value {
        case "Low": return store.t(value, "Rendah")
        case "Medium": return store.t(value, "Sedang")
        case "High": return store.t(value, "Tinggi")
        case "To Do": return store.t(value, "Belum Mulai")
        case "In Progress": return store.t(value, "Sedang Dikerjakan")
        case "Completed": return store.t(value, "Selesai")
        default: return value
        }
    }
    var body: some View {
        ActionButton(title: title + " · " + display(value) + "  ▾", primary: false) { showing = true }
            .sheet(isPresented: $showing) {
                NavigationStack {
                    ScrollView {
                        VStack(spacing: 10) {
                            ForEach(options, id: \.self) { item in
                                ActionButton(title: display(item), primary: item == value) {
                                    value = item; showing = false
                                }
                            }
                        }.padding(20)
                    }.background(Theme.paper)
                        .navigationTitle(title).navigationBarTitleDisplayMode(.inline)
                        .toolbar { ToolbarItem(placement: .cancellationAction) {
                            Button(store.t("Close", "Tutup")) { showing = false }
                        } }
                }.presentationDetents([.medium, .large])
            }
    }
}

struct EntryEditor: View {
    @EnvironmentObject var store: BelajarStore
    @Environment(\.dismiss) private var dismiss
    let initial: Entry
    @State private var entry: Entry
    @State private var error = false
    @State private var deleting = false
    init(initial: Entry) {
        self.initial = initial
        _entry = State(initialValue: initial)
    }
    private var existing: Bool { store.entries.contains { $0.id == initial.id } }
    private var study: Bool { entry.kind == .study }
    private var journal: Bool { entry.kind == .journal }
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    TextField(journal ? store.t("Title (optional)", "Judul (opsional)") :
                              study ? store.t("Study material", "Materi belajar") : store.t("Task name", "Nama tugas"),
                              text: $entry.name).textFieldStyle(.roundedBorder)
                    if study || journal {
                        DatePicker(store.t("Date", "Tanggal"), selection: $entry.date, in: ...Date(), displayedComponents: .date)
                    } else {
                        DatePicker(store.t("Due date", "Tenggat"), selection: $entry.date, displayedComponents: .date)
                    }
                    if study {
                        let teachers = Array(Set(store.entries.filter { $0.kind == .study && !$0.teacher.isEmpty }.map(\.teacher))).sorted()
                        if !teachers.isEmpty {
                            Menu(store.t("Choose teacher", "Pilih pengajar")) {
                                ForEach(teachers, id: \.self) { teacher in Button(teacher) { entry.teacher = teacher } }
                            }
                        }
                        TextField(store.t("Teacher", "Pengajar"), text: $entry.teacher).textFieldStyle(.roundedBorder)
                        Stepper("\(store.t("Duration", "Durasi")) · \(entry.minutes) min", value: $entry.minutes, in: 1...1440)
                    }
                    if !journal {
                        let categories = Array(Set(store.entries.filter { $0.kind == entry.kind && !$0.category.isEmpty }.map(\.category))).sorted()
                        if !categories.isEmpty {
                            Menu(store.t("Choose category", "Pilih kategori")) {
                                ForEach(categories, id: \.self) { category in Button(category) { entry.category = category } }
                            }
                        }
                        TextField(store.t("Add category", "Tambah kategori"), text: $entry.category).textFieldStyle(.roundedBorder)
                    }
                    if journal {
                        Text(store.t("Mood", "Suasana hati")).font(.headline)
                        HStack {
                            ForEach(["😄", "🙂", "😐", "😔", "😡"], id: \.self) { mood in
                                Button { entry.mood = mood } label: {
                                    Text(mood).font(.system(size: 25)).frame(maxWidth: .infinity).padding(.vertical, 10)
                                        .background(entry.mood == mood ? Theme.line : .white, in: RoundedRectangle(cornerRadius: 10))
                                }.buttonStyle(.plain)
                            }
                        }
                        Toggle(store.t("Favorite", "Favorit"), isOn: $entry.favorite)
                    }
                    if entry.kind == .task {
                        ChoiceControl(title: store.t("Priority", "Prioritas"), value: $entry.priority, options: ["Low", "Medium", "High"])
                        ChoiceControl(title: store.t("Status", "Status"), value: $entry.status, options: ["To Do", "In Progress", "Completed"])
                    }
                    Text(study ? store.t("What I Learned", "Yang Kupelajari") :
                         journal ? store.t("Journal", "Jurnal") : store.t("Description", "Deskripsi")).font(.headline)
                    TextEditor(text: $entry.text).frame(minHeight: 120).padding(8)
                        .background(.white, in: RoundedRectangle(cornerRadius: 12))
                        .overlay(RoundedRectangle(cornerRadius: 12).stroke(Theme.line, lineWidth: 1))
                    if error { Text(store.t("Enter a name or choose a mood first.", "Isi nama atau pilih suasana hati dahulu.")).foregroundStyle(.red) }
                    ActionButton(title: store.t("Save", "Simpan")) {
                        if (!journal && entry.name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty) || (journal && entry.mood.isEmpty) {
                            error = true
                        } else {
                            if journal && entry.name.isEmpty { entry.name = store.dateLabel(entry.date) }
                            store.upsert(entry); dismiss()
                        }
                    }
                    if existing { ActionButton(title: store.t("Delete", "Hapus"), primary: false) { deleting = true } }
                }.padding(20)
            }.background(Theme.paper)
                .navigationTitle(existing ? store.t("Edit entry", "Ubah catatan") : store.t("New entry", "Catatan baru"))
                .navigationBarTitleDisplayMode(.inline)
                .toolbar { ToolbarItem(placement: .cancellationAction) {
                    Button(store.t("Cancel", "Batal")) { dismiss() }
                } }
                .confirmationDialog(store.t("Delete entry?", "Hapus catatan?"), isPresented: $deleting, titleVisibility: .visible) {
                    Button(store.t("Delete", "Hapus"), role: .destructive) { store.remove(entry); dismiss() }
                    Button(store.t("Cancel", "Batal"), role: .cancel) { }
                }
        }
    }
}

struct SettingsView: View {
    @EnvironmentObject var store: BelajarStore
    private var language: Binding<String> {
        Binding(get: { store.indonesian ? "Bahasa Indonesia" : "English" },
                set: { store.indonesian = $0 == "Bahasa Indonesia" })
    }
    private var goal: Binding<String> {
        Binding(get: { "\(store.goal) min" }, set: { store.goal = Int($0.split(separator: " ").first ?? "") ?? 60 })
    }
    private var week: Binding<String> {
        Binding(get: { store.sunday ? store.t("Sunday", "Minggu") : store.t("Monday", "Senin") },
                set: { store.sunday = $0 == store.t("Sunday", "Minggu") })
    }
    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                ChoiceControl(title: "Language / Bahasa", value: language, options: ["English", "Bahasa Indonesia"])
                ChoiceControl(title: store.t("Daily goal", "Target harian"), value: goal,
                              options: ["15 min", "30 min", "45 min", "60 min", "90 min", "120 min"])
                ChoiceControl(title: store.t("Week starts", "Awal minggu"), value: week,
                              options: [store.t("Sunday", "Minggu"), store.t("Monday", "Senin")])
                Panel {
                    Text("BelajarKu 0.1.0").font(.headline)
                    Text(store.t("Data is stored on this device.", "Data disimpan di perangkat ini."))
                        .foregroundStyle(Theme.muted)
                }
            }.padding(20)
        }.background(Theme.paper)
            .navigationTitle(store.t("Settings", "Pengaturan")).navigationBarTitleDisplayMode(.inline)
    }
}
