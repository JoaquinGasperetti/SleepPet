import * as hmUI from '@zos/ui'

Page({
  build() {
    hmUI.createWidget(hmUI.widget.TEXT, {
      x: 40,
      y: 120,
      w: 400,
      h: 70,
      color: 0x67e8f9,
      text_size: 40,
      align_h: hmUI.align.CENTER_H,
      text: '🌙 Lumi'
    })

    hmUI.createWidget(hmUI.widget.TEXT, {
      x: 40,
      y: 205,
      w: 400,
      h: 60,
      color: 0xf8fafc,
      text_size: 32,
      align_h: hmUI.align.CENTER_H,
      text: 'SleepPet conectado'
    })

    hmUI.createWidget(hmUI.widget.TEXT, {
      x: 40,
      y: 280,
      w: 400,
      h: 50,
      color: 0x94a3b8,
      text_size: 24,
      align_h: hmUI.align.CENTER_H,
      text: 'Conectá Side Service BLE'
    })
  }
})
