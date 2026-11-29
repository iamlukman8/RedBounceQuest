package com.redbounce.quest.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** All pixel-art images, turned into bitmaps Compose can draw. Create once and reuse. */
class Sprites {
    val redBrick = PixelArt.redBrick().toImageBitmap()
    val brownBrick = PixelArt.brownBrick().toImageBitmap()
    val stone = PixelArt.stone().toImageBitmap()
    val backWall = PixelArt.backWall().toImageBitmap()
    val spikeUp = PixelArt.spikes().toImageBitmap()
    val spikeDown = PixelArt.spikes().flippedVertically().toImageBitmap()
    val coin = PixelArt.coin().toImageBitmap()
    val ring = PixelArt.ring().toImageBitmap()
    val springIdle = PixelArt.spring(extended = false).toImageBitmap()
    val springOut = PixelArt.spring(extended = true).toImageBitmap()
    val cloud = PixelArt.cloud().toImageBitmap()
    val platform = PixelArt.platform().toImageBitmap()
}

private fun PixelImage.toImageBitmap(): ImageBitmap =
    Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
