import SwiftUI

@main
struct BelajarKuApp: App {
    @StateObject private var store = BelajarStore()
    var body: some Scene {
        WindowGroup {
            HomeView()
                .environmentObject(store)
                .preferredColorScheme(.light)
                .tint(Theme.ink)
        }
    }
}

enum Theme {
    static let ink = Color(red: 0.09, green: 0.09, blue: 0.09)
    static let paper = Color(red: 0.969, green: 0.969, blue: 0.961)
    static let line = Color(red: 0.83, green: 0.83, blue: 0.82)
    static let muted = Color(white: 0.38)
}

struct Panel<Content: View>: View {
    @ViewBuilder var content: Content
    var body: some View {
        VStack(alignment: .leading, spacing: 10) { content }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(16)
            .background(.white, in: RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(Theme.line, lineWidth: 1))
    }
}

struct ActionButton: View {
    let title: String
    var primary = true
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            Text(title).font(.system(size: 16, weight: .semibold))
                .frame(maxWidth: .infinity).padding(.vertical, 13)
                .foregroundStyle(primary ? Color.white : Theme.ink)
                .background(primary ? Theme.ink : Color.white, in: RoundedRectangle(cornerRadius: 12))
                .overlay(RoundedRectangle(cornerRadius: 12).stroke(primary ? Theme.ink : Theme.line, lineWidth: 1))
        }.buttonStyle(.plain)
    }
}

struct HomeView: View {
    @EnvironmentObject var store: BelajarStore
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 12) {
                    Text(store.t("Choose a feature", "Pilih fitur"))
                        .font(.system(size: 28, weight: .bold)).padding(.top, 18)
                    Text(store.t("Your learning and daily life, organized.", "Belajar dan kegiatan harianmu."))
                        .font(.subheadline).foregroundStyle(Theme.muted).padding(.bottom, 10)
                    NavigationLink { StudyView() } label: {
                        MenuCard(icon: "book", title: store.t("Learning Tracker", "Pelacak Belajar"),
                                 subtitle: store.t("Track your study sessions", "Catat sesi belajar"))
                    }
                    NavigationLink { CollectionView(kind: .journal) } label: {
                        MenuCard(icon: "book.closed", title: store.t("Daily Journal", "Jurnal Harian"),
                                 subtitle: store.t("Write and reflect", "Tulis jurnal harian"))
                    }
                    NavigationLink { CollectionView(kind: .task) } label: {
                        MenuCard(icon: "checkmark.square", title: "To-Do",
                                 subtitle: store.t("Manage your tasks", "Kelola tugas"))
                    }
                }.padding(20)
            }
            .background(Theme.paper)
            .navigationTitle("BelajarKu")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    NavigationLink { SettingsView() } label: { Image(systemName: "gearshape") }
                        .accessibilityLabel(store.t("Settings", "Pengaturan"))
                }
            }
        }
    }
}

struct MenuCard: View {
    let icon: String
    let title: String
    let subtitle: String
    var body: some View {
        HStack(spacing: 14) {
            Image(systemName: icon).font(.system(size: 25, weight: .medium))
                .foregroundStyle(.white).frame(width: 54, height: 54)
                .background(Theme.ink, in: RoundedRectangle(cornerRadius: 12))
            VStack(alignment: .leading, spacing: 3) {
                Text(title).font(.system(size: 18, weight: .bold)).foregroundStyle(Theme.ink)
                Text(subtitle).font(.system(size: 13)).foregroundStyle(Theme.muted)
            }
            Spacer()
            Image(systemName: "chevron.right").font(.system(size: 14, weight: .semibold))
                .foregroundStyle(Theme.muted)
        }.padding(14).frame(maxWidth: .infinity, alignment: .leading)
            .background(.white, in: RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(Theme.line, lineWidth: 1))
    }
}
