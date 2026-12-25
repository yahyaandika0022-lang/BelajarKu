import Foundation
import SwiftUI

enum EntryKind: String, Codable, CaseIterable {
    case study, journal, task
}

struct Entry: Identifiable, Codable, Equatable {
    var id = UUID()
    var kind: EntryKind
    var name = ""
    var date = Date()
    var teacher = ""
    var category = ""
    var minutes = 30
    var text = ""
    var mood = ""
    var priority = "Medium"
    var status = "To Do"
    var favorite = false
}

@MainActor
final class BelajarStore: ObservableObject {
    private let defaults = UserDefaults.standard
    @Published var entries: [Entry] = [] { didSet { save() } }
    @Published var indonesian = false { didSet { save() } }
    @Published var goal = 60 { didSet { save() } }
    @Published var sunday = true { didSet { save() } }
    @Published var dayOff: Date? = nil { didSet { save() } }
    @Published var timerStart: Date? = nil { didSet { save() } }
    @Published var timerElapsed: TimeInterval = 0 { didSet { save() } }

    private struct Saved: Codable {
        var entries: [Entry]
        var indonesian: Bool
        var goal: Int
        var sunday: Bool
        var dayOff: Date?
        var timerStart: Date?
        var timerElapsed: TimeInterval
    }
    init() {
        if let data = defaults.data(forKey: "belajarku.ios"),
           let saved = try? JSONDecoder().decode(Saved.self, from: data) {
            entries = saved.entries
            indonesian = saved.indonesian
            goal = max(1, saved.goal)
            sunday = saved.sunday
            dayOff = saved.dayOff
            timerStart = saved.timerStart
            timerElapsed = saved.timerElapsed
        }
    }
    private func save() {
        let saved = Saved(entries: entries, indonesian: indonesian, goal: goal, sunday: sunday,
                          dayOff: dayOff, timerStart: timerStart, timerElapsed: timerElapsed)
        if let data = try? JSONEncoder().encode(saved) { defaults.set(data, forKey: "belajarku.ios") }
    }
    func t(_ en: String, _ id: String) -> String { indonesian ? id : en }
    func upsert(_ entry: Entry) {
        if let i = entries.firstIndex(where: { $0.id == entry.id }) { entries[i] = entry }
        else { entries.append(entry) }
    }
    func remove(_ entry: Entry) { entries.removeAll { $0.id == entry.id } }
    func elapsed(at date: Date = Date()) -> TimeInterval {
        timerElapsed + (timerStart.map { max(0, date.timeIntervalSince($0)) } ?? 0)
    }
    func toggleTimer() {
        if timerStart != nil {
            let value = elapsed()
            timerStart = nil
            timerElapsed = value
        } else { timerStart = Date() }
    }
    func stopTimer() -> Int {
        let minutes = max(1, Int(ceil(elapsed() / 60)))
        timerStart = nil
        timerElapsed = 0
        return minutes
    }
    func weeklyDays() -> [Date] {
        let cal = Calendar.current
        let today = cal.startOfDay(for: Date())
        let weekday = cal.component(.weekday, from: today)
        let offset = (weekday - (sunday ? 1 : 2) + 7) % 7
        let start = cal.date(byAdding: .day, value: -offset, to: today) ?? today
        return (0..<7).compactMap { cal.date(byAdding: .day, value: $0, to: start) }
    }
    func dateLabel(_ date: Date, format: String = "MMM d, yyyy") -> String {
        let f = DateFormatter()
        f.locale = Locale(identifier: indonesian ? "id_ID" : "en_US")
        f.dateFormat = format
        return f.string(from: date)
    }
}
