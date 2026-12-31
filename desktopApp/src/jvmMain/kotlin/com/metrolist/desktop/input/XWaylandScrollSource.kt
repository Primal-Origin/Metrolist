/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.input

import com.metrolist.shared.utils.Logger
import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.NativeLong
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Tells a touchpad from a mouse wheel under XWayland.
 *
 * XWayland turns every ten units of touchpad travel into one wheel click, and AWT reads only the clicks, so
 * both devices look like whole notches. XInput2 still reports the fraction behind each click: a wheel turns
 * in eighths of a notch at the finest, a touchpad in anything.
 *
 * The raw events come over a connection of their own, ahead of the click AWT gets for the same movement.
 */
internal object XWaylandScrollSource {
    private const val XI_RAW_MOTION = 17
    private const val XI_ALL_MASTER_DEVICES = 1
    private const val GENERIC_EVENT = 35

    // XWayland numbers its scroll valuators after the two pointer axes.
    private const val HORIZONTAL_VALUATOR = 2
    private const val VERTICAL_VALUATOR = 3

    // Offsets in XGenericEventCookie, XIRawEvent and XIEventMask on 64-bit Linux.
    private const val EVENT_TYPE = 0L
    private const val COOKIE_EXTENSION = 32L
    private const val COOKIE_EVTYPE = 36L
    private const val COOKIE_DATA = 48L
    private const val RAW_MASK_LENGTH = 64L
    private const val RAW_MASK = 72L
    private const val RAW_VALUES = 88L
    private const val XEVENT_BYTES = 192L
    private const val EVENT_MASK_BYTES = 16L

    private val classifier = ScrollClassifier()

    @Volatile private var touchpad = false

    private val started: Boolean by lazy {
        runCatching { start() }
            .onFailure { Logger.w("XWaylandScrollSource", "Cannot watch XInput2 scroll events", it) }
            .getOrDefault(false)
    }

    /** Returns null when XInput2 cannot be watched, which leaves AWT's clicks as they are. */
    fun install(): XWaylandScrollSource? = takeIf { started }

    /** Whether the latest scroll movement came from a touchpad. */
    fun isTouchpad(): Boolean = touchpad

    private fun start(): Boolean {
        val display = X11.lib.XOpenDisplay(null) ?: return false
        val opcode = IntByReference()
        val major = IntByReference(2)
        val minor = IntByReference(2)
        val available =
            X11.lib.XQueryExtension(display, "XInputExtension", opcode, IntByReference(), IntByReference()) != 0 &&
                XInput.lib.XIQueryVersion(display, major, minor) == 0
        if (!available) {
            X11.lib.XCloseDisplay(display)
            return false
        }
        val bits = Memory(XI_RAW_MOTION / 8 + 1L).apply { clear() }
        bits.setByte(XI_RAW_MOTION / 8L, (1 shl (XI_RAW_MOTION % 8)).toByte())
        val mask = Memory(EVENT_MASK_BYTES).apply { clear() }
        mask.setInt(0, XI_ALL_MASTER_DEVICES)
        mask.setInt(4, bits.size().toInt())
        mask.setPointer(8, bits)
        XInput.lib.XISelectEvents(display, X11.lib.XDefaultRootWindow(display), mask, 1)
        X11.lib.XFlush(display)
        thread(name = "xwayland-scroll", isDaemon = true) { read(display, opcode.value) }
        return true
    }

    private fun read(
        display: Pointer,
        opcode: Int,
    ) {
        val event = Memory(XEVENT_BYTES)
        runCatching {
            while (true) {
                X11.lib.XNextEvent(display, event)
                if (event.getInt(EVENT_TYPE) != GENERIC_EVENT || event.getInt(COOKIE_EXTENSION) != opcode) continue
                if (X11.lib.XGetEventData(display, event) == 0) continue
                if (event.getInt(COOKIE_EVTYPE) == XI_RAW_MOTION) event.getPointer(COOKIE_DATA)?.let(::onRawMotion)
                X11.lib.XFreeEventData(display, event)
            }
        }.onFailure { Logger.w("XWaylandScrollSource", "Stopped watching XInput2 scroll events", it) }
    }

    private fun onRawMotion(raw: Pointer) {
        val length = raw.getInt(RAW_MASK_LENGTH)
        val mask = raw.getPointer(RAW_MASK) ?: return
        val values = raw.getPointer(RAW_VALUES) ?: return
        // Values are packed in the order of the bits set in the mask.
        var index = 0L
        for (valuator in 0 until minOf(length * 8, VERTICAL_VALUATOR + 1)) {
            if (mask.getByte(valuator / 8L).toInt() and (1 shl (valuator % 8)) == 0) continue
            val value = values.getDouble(index++ * Double.SIZE_BYTES)
            // The end of a gesture reports zero, which says nothing about the device.
            if (valuator >= HORIZONTAL_VALUATOR && value != 0.0) {
                touchpad = classifier.isTouchpad(value, System.nanoTime() / 1_000_000)
            }
        }
    }

    @Suppress("FunctionName")
    private interface X11 : Library {
        fun XOpenDisplay(name: String?): Pointer?

        fun XCloseDisplay(display: Pointer): Int

        fun XDefaultRootWindow(display: Pointer): NativeLong

        fun XQueryExtension(
            display: Pointer,
            name: String,
            opcode: IntByReference,
            event: IntByReference,
            error: IntByReference,
        ): Int

        fun XNextEvent(
            display: Pointer,
            event: Pointer,
        ): Int

        fun XGetEventData(
            display: Pointer,
            cookie: Pointer,
        ): Int

        fun XFreeEventData(
            display: Pointer,
            cookie: Pointer,
        )

        fun XFlush(display: Pointer): Int

        companion object {
            val lib: X11 by lazy { Native.load("X11", X11::class.java) }
        }
    }

    @Suppress("FunctionName")
    private interface XInput : Library {
        fun XIQueryVersion(
            display: Pointer,
            major: IntByReference,
            minor: IntByReference,
        ): Int

        fun XISelectEvents(
            display: Pointer,
            window: NativeLong,
            masks: Pointer,
            count: Int,
        ): Int

        companion object {
            val lib: XInput by lazy { Native.load("Xi", XInput::class.java) }
        }
    }
}

// A touchpad gesture reports at frame rate, so a longer gap starts a new gesture.
private const val GESTURE_GAP_MS = 150L
private const val PARTS_PER_NOTCH = 8
private const val PART_TOLERANCE = 0.001

/** Judges a gesture by its movements, because one of them can be a whole number of wheel parts by chance. */
internal class ScrollClassifier {
    private var touchpadUntil = Long.MIN_VALUE

    fun isTouchpad(
        notches: Double,
        timeMillis: Long,
    ): Boolean {
        val parts = notches * PARTS_PER_NOTCH
        if (abs(parts - parts.roundToInt()) <= PART_TOLERANCE && timeMillis >= touchpadUntil) return false
        touchpadUntil = timeMillis + GESTURE_GAP_MS
        return true
    }
}
