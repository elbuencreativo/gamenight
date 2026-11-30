// Genera el banner de Android TV y el ícono PNG de GameNight (opción B: d20).
// Uso: swift tools/brand/make_assets.swift .
import AppKit
import CoreText

let root = URL(fileURLWithPath: CommandLine.arguments.count > 1 ? CommandLine.arguments[1] : ".")
let fontURL = root.appendingPathComponent("design/src/main/res/font/outfit.ttf")
CTFontManagerRegisterFontsForURL(fontURL as CFURL, .process, nil)

func color(_ hex: UInt32, _ a: CGFloat = 1) -> CGColor {
    CGColor(red: CGFloat((hex >> 16) & 0xFF) / 255, green: CGFloat((hex >> 8) & 0xFF) / 255, blue: CGFloat(hex & 0xFF) / 255, alpha: a)
}

func background(_ ctx: CGContext, _ w: CGFloat, _ h: CGFloat) {
    let g = CGGradient(colorsSpace: CGColorSpaceCreateDeviceRGB(), colors: [color(0x1F1250), color(0x0B0820), color(0x05040F)] as CFArray, locations: [0, 0.6, 1])!
    ctx.drawRadialGradient(g, startCenter: CGPoint(x: w * 0.3, y: h * 0.75), startRadius: 0, endCenter: CGPoint(x: w * 0.3, y: h * 0.75), endRadius: max(w, h) * 0.95, options: [.drawsAfterEndLocation])
}

/// Dibuja el d20 en un cuadro de 108×108 (mismas coordenadas que el vector), con el origen arriba a la izquierda.
func d20(_ ctx: CGContext, scale s: CGFloat, at o: CGPoint) {
    func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: o.x + x * s, y: o.y + y * s) }
    let hex = [p(54, 24), p(80, 39), p(80, 69), p(54, 84), p(28, 69), p(28, 39)]
    ctx.setLineJoin(.round)
    ctx.setShadow(offset: .zero, blur: 6 * s, color: color(0xE8C987, 0.45))
    ctx.addLines(between: hex); ctx.closePath()
    ctx.setFillColor(color(0xE8C987, 0.06)); ctx.setStrokeColor(color(0xE8C987)); ctx.setLineWidth(2.2 * s)
    ctx.drawPath(using: .fillStroke)
    ctx.setShadow(offset: .zero, blur: 0, color: nil)
    ctx.addLines(between: [p(54, 38), p(68, 62), p(40, 62)]); ctx.closePath()
    ctx.setFillColor(color(0xE8C987, 0.10)); ctx.setLineWidth(1.2 * s); ctx.drawPath(using: .fillStroke)
    ctx.setStrokeColor(color(0xE8C987, 0.45)); ctx.setLineWidth(1 * s)
    for (a, b) in [((54, 24), (54, 38)), ((80, 69), (68, 62)), ((28, 69), (40, 62)), ((28, 39), (40, 62)), ((80, 39), (68, 62)), ((54, 84), (40, 62)), ((54, 84), (68, 62))] {
        ctx.move(to: p(CGFloat(a.0), CGFloat(a.1))); ctx.addLine(to: p(CGFloat(b.0), CGFloat(b.1)))
    }
    ctx.strokePath()
    ctx.setFillColor(color(0x3EE0FF)); ctx.fillEllipse(in: CGRect(x: o.x + (54 - 3.2) * s, y: o.y + (53.5 - 3.2) * s, width: 6.4 * s, height: 6.4 * s))
}

func render(_ w: Int, _ h: Int, _ draw: (CGContext, CGFloat, CGFloat) -> Void, to path: String) {
    let ctx = CGContext(data: nil, width: w, height: h, bitsPerComponent: 8, bytesPerRow: 0, space: CGColorSpaceCreateDeviceRGB(),
                        bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
    // Origen arriba a la izquierda, como en Android.
    ctx.translateBy(x: 0, y: CGFloat(h)); ctx.scaleBy(x: 1, y: -1)
    draw(ctx, CGFloat(w), CGFloat(h))
    let rep = NSBitmapImageRep(cgImage: ctx.makeImage()!)
    let url = root.appendingPathComponent(path)
    try? FileManager.default.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
    try! rep.representation(using: .png, properties: [:])!.write(to: url)
    print("escrito \(path) (\(w)×\(h))")
}

func banner(_ ctx: CGContext, _ w: CGFloat, _ h: CGFloat) {
    ctx.saveGState(); ctx.translateBy(x: 0, y: h); ctx.scaleBy(x: 1, y: -1); background(ctx, w, h); ctx.restoreGState()
    let s = h / 180
    d20(ctx, scale: 0.78 * s, at: CGPoint(x: 26 * s, y: 48 * s))
    // Texto "GameNight" con Outfit SemiBold
    let base = CTFontCreateWithName("Outfit" as CFString, 34 * s, nil)
    let font = CTFontCreateCopyWithAttributes(base, 34 * s, nil, CTFontDescriptorCreateWithAttributes([kCTFontVariationAttribute: [0x77676874: 600]] as CFDictionary))
    let attr = NSAttributedString(string: "GameNight", attributes: [.font: font, .foregroundColor: NSColor(cgColor: color(0xF4F0FF))!])
    let line = CTLineCreateWithAttributedString(attr)
    ctx.saveGState(); ctx.textMatrix = CGAffineTransform(scaleX: 1, y: -1)
    ctx.textPosition = CGPoint(x: 122 * s, y: 101 * s); CTLineDraw(line, ctx); ctx.restoreGState()
    ctx.setStrokeColor(color(0xE8C987)); ctx.setLineWidth(1.2 * s)
    ctx.move(to: CGPoint(x: 124 * s, y: 114 * s)); ctx.addLine(to: CGPoint(x: 200 * s, y: 114 * s)); ctx.strokePath()
}

func icon(_ ctx: CGContext, _ w: CGFloat, _ h: CGFloat) {
    ctx.saveGState(); ctx.translateBy(x: 0, y: h); ctx.scaleBy(x: 1, y: -1); background(ctx, w, h); ctx.restoreGState()
    d20(ctx, scale: w / 108, at: .zero)
}

render(640, 360, banner, to: "tv/src/main/res/drawable-xhdpi/banner.png")
render(960, 540, banner, to: "tv/src/main/res/drawable-xxhdpi/banner.png")
render(512, 512, icon, to: "branding/gamenight-icon-512.png")
render(1280, 720, banner, to: "branding/gamenight-banner.png")
