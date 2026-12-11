import SwiftUI
import SharedLogic

// iOS 화면은 2027.01 이후 SwiftUI로 작성 예정. 지금은 SharedLogic 연결만 확인하는 최소 화면.
struct ContentView: View {
    var body: some View {
        Text("잇담")
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .padding()
    }
}

struct ContentView_Previews: PreviewProvider {
    static var previews: some View {
        ContentView()
    }
}
