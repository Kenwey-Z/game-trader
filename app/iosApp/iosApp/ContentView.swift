import SwiftUI
import UIKit
import ComposeApp

// Envuelve el controlador de Compose (MainViewController, en iosMain) para usarlo desde SwiftUI
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

// La app ocupa toda la pantalla: Compose ya respeta la barra de estado y la barra de inicio
struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
    }
}
