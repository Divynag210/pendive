import SwiftUI

/// A device sending photos along an arc into a pendrive.
struct HeroIllustration: View {
    let syncing: Bool
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 30, paused: reduceMotion)) { timeline in
            Canvas { context, size in
                let speed = syncing ? 0.75 : 0.22
                let time = reduceMotion
                    ? 0.15
                    : timeline.date.timeIntervalSinceReferenceDate * speed
                draw(context, size: size, time: CGFloat(time.truncatingRemainder(dividingBy: 1000)))
            }
        }
        .accessibilityHidden(true)
    }

    private func draw(_ context: GraphicsContext, size: CGSize, time: CGFloat) {
        let unit = size.height / 100
        // Devices stay near each other on very wide screens.
        let width = min(size.width, size.height * 3.2)
        let left = (size.width - width) / 2
        let phone = CGPoint(x: left + width * 0.17, y: size.height * 0.56)
        let drive = CGPoint(x: left + width * 0.83, y: size.height * 0.60)
        let start = CGPoint(x: phone.x + 20 * unit, y: phone.y - 12 * unit)
        let end = CGPoint(x: drive.x - 4 * unit, y: drive.y - 40 * unit)
        let control = CGPoint(x: size.width / 2, y: -size.height * 0.22)

        for center in [phone, drive] {
            context.fill(circle(center, 46 * unit), with: .color(.white.opacity(0.08)))
            context.fill(circle(center, 34 * unit), with: .color(.white.opacity(0.07)))
        }

        var track = Path()
        track.move(to: start)
        track.addQuadCurve(to: end, control: control)
        context.stroke(
            track,
            with: .color(.white.opacity(0.45)),
            style: StrokeStyle(
                lineWidth: 1.6 * unit,
                lineCap: .round,
                dash: [2 * unit, 5 * unit],
                dashPhase: -(time * 60).truncatingRemainder(dividingBy: 7) * unit
            )
        )

        drawPhone(context, center: phone, unit: unit)
        drawPendrive(context, center: drive, unit: unit, time: time)

        let accents = [Brand.amber, Brand.coral, Brand.teal]
        for (index, accent) in accents.enumerated() {
            let t = (time + CGFloat(index) / 3).truncatingRemainder(dividingBy: 1)
            let u = 1 - t
            let point = CGPoint(
                x: u * u * start.x + 2 * u * t * control.x + t * t * end.x,
                y: u * u * start.y + 2 * u * t * control.y + t * t * end.y
            )
            var card = context
            card.opacity = Double(max(0, min(1, min(t, u) * 6)))
            card.translateBy(x: point.x, y: point.y)
            card.rotate(by: .degrees(Double(-18 + 36 * t)))
            drawPhotoCard(card, unit: unit * (0.8 + 0.35 * sin(t * .pi)), accent: accent)
        }
    }

    private func circle(_ center: CGPoint, _ radius: CGFloat) -> Path {
        Path(ellipseIn: CGRect(x: center.x - radius, y: center.y - radius,
                               width: radius * 2, height: radius * 2))
    }

    private func rounded(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat, _ r: CGFloat) -> Path {
        Path(roundedRect: CGRect(x: x, y: y, width: w, height: h), cornerRadius: r, style: .continuous)
    }

    private func drawPhone(_ context: GraphicsContext, center: CGPoint, unit: CGFloat) {
        let x = center.x - 20 * unit
        let y = center.y - 36 * unit
        context.fill(rounded(x, y, 40 * unit, 72 * unit, 9 * unit), with: .color(.white))
        context.fill(
            rounded(x + 3 * unit, y + 3 * unit, 34 * unit, 66 * unit, 7 * unit),
            with: .linearGradient(
                Gradient(colors: [Brand.indigo, Brand.violet]),
                startPoint: CGPoint(x: center.x, y: y),
                endPoint: CGPoint(x: center.x, y: y + 72 * unit)
            )
        )
        let tiles = [Brand.amber, Brand.teal, Brand.coral, Brand.mint, Brand.coral,
                     Brand.amber, Brand.teal, Brand.mint, Brand.amber]
        for (index, color) in tiles.enumerated() {
            let tileX = x + (6 + CGFloat(index % 3) * 10) * unit
            let tileY = y + (17 + CGFloat(index / 3) * 12) * unit
            context.fill(rounded(tileX, tileY, 8 * unit, 10 * unit, 2 * unit), with: .color(color))
        }
        context.fill(
            rounded(center.x - 7 * unit, y + 7 * unit, 14 * unit, 3.5 * unit, 2 * unit),
            with: .color(.white.opacity(0.8))
        )
    }

    private func drawPendrive(_ context: GraphicsContext, center: CGPoint, unit: CGFloat, time: CGFloat) {
        context.fill(
            rounded(center.x - 10 * unit, center.y - 36 * unit, 20 * unit, 20 * unit, 2 * unit),
            with: .color(Color(red: 0.89, green: 0.91, blue: 0.96))
        )
        for dx: CGFloat in [-6, 2] {
            context.fill(
                Path(CGRect(x: center.x + dx * unit, y: center.y - 31 * unit, width: 4 * unit, height: 5 * unit)),
                with: .color(Brand.indigo)
            )
        }
        let x = center.x - 16 * unit
        let y = center.y - 20 * unit
        context.fill(
            rounded(x, y, 32 * unit, 54 * unit, 10 * unit),
            with: .linearGradient(
                Gradient(colors: [Brand.mint, Brand.teal]),
                startPoint: CGPoint(x: x, y: y),
                endPoint: CGPoint(x: x + 32 * unit, y: y + 54 * unit)
            )
        )
        context.fill(rounded(x + 5 * unit, y + 6 * unit, 5 * unit, 32 * unit, 3 * unit),
                     with: .color(.white.opacity(0.45)))
        let blink = 0.35 + 0.65 * (0.5 + 0.5 * sin(time * 2 * .pi * 3))
        context.fill(circle(CGPoint(x: center.x, y: center.y + 24 * unit), 3 * unit),
                     with: .color(.white.opacity(Double(blink))))
    }

    /// Drawn around the origin, which the caller has moved and turned.
    private func drawPhotoCard(_ context: GraphicsContext, unit: CGFloat, accent: Color) {
        let x = -11 * unit
        let y = -9 * unit
        context.fill(rounded(x, y, 22 * unit, 18 * unit, 3 * unit), with: .color(.white))
        context.fill(rounded(x + 2 * unit, y + 2 * unit, 18 * unit, 14 * unit, 2 * unit), with: .color(accent))
        context.fill(circle(CGPoint(x: x + 6.5 * unit, y: y + 6 * unit), 2.2 * unit), with: .color(.white))
        var hill = Path()
        hill.move(to: CGPoint(x: x + 3 * unit, y: y + 15 * unit))
        hill.addLine(to: CGPoint(x: x + 10 * unit, y: y + 8 * unit))
        hill.addLine(to: CGPoint(x: x + 13 * unit, y: y + 11 * unit))
        hill.addLine(to: CGPoint(x: x + 15 * unit, y: y + 9 * unit))
        hill.addLine(to: CGPoint(x: x + 19 * unit, y: y + 15 * unit))
        hill.closeSubpath()
        context.fill(hill, with: .color(.white.opacity(0.9)))
    }
}

/// The illustration on its gradient panel.
struct HeroPanel: View {
    let syncing: Bool
    var height: CGFloat = 170

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text("Your memories, safe on a pendrive")
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(.white.opacity(0.9))
            HeroIllustration(syncing: syncing)
                .frame(height: height)
        }
        .padding(18)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Brand.header, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
    }
}

/// Circular progress with a colour sweep.
struct ProgressRing: View {
    let fraction: Double

    var body: some View {
        ZStack {
            Circle().stroke(Color.primary.opacity(0.08), lineWidth: 16)
            Circle()
                .trim(from: 0, to: max(0.001, min(fraction, 1)))
                .stroke(
                    AngularGradient(colors: [Brand.violet, Brand.blue, Brand.teal, Brand.violet], center: .center),
                    style: StrokeStyle(lineWidth: 16, lineCap: .round)
                )
                .rotationEffect(.degrees(-90)) // begin at twelve o'clock
        }
        .padding(8)
        .animation(.easeInOut(duration: 0.4), value: fraction)
    }
}

/// A tick, or an exclamation mark, that springs into place.
struct ResultMark: View {
    let success: Bool
    @State private var shown = false

    var body: some View {
        let colors = success ? [Brand.teal, Color.green] : [Brand.amber, Brand.coral]
        ZStack {
            Circle().fill(colors[0].opacity(0.18))
            Circle()
                .fill(LinearGradient(colors: colors, startPoint: .topLeading, endPoint: .bottomTrailing))
                .padding(16)
            Image(systemName: success ? "checkmark" : "exclamationmark")
                .font(.system(size: 46, weight: .bold))
                .foregroundStyle(.white)
        }
        .frame(width: 120, height: 120)
        .scaleEffect(shown ? 1 : 0.2)
        .opacity(shown ? 1 : 0)
        .onAppear {
            withAnimation(.spring(response: 0.5, dampingFraction: 0.6)) { shown = true }
        }
        .accessibilityHidden(true)
    }
}
