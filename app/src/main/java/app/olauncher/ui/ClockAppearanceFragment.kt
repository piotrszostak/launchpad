package app.olauncher.ui

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import app.olauncher.R
import app.olauncher.data.Prefs
import app.olauncher.data.SAME_AS_APP_FONT
import app.olauncher.databinding.FragmentClockAppearanceBinding
import app.olauncher.helper.ClockAppearance
import app.olauncher.helper.NoteFont
import app.olauncher.helper.Steps

/** Edits clock/date look; every change is written to [Prefs] immediately and the preview re-applied. */
class ClockAppearanceFragment : BaseFragment() {
    private var _binding: FragmentClockAppearanceBinding? = null
    private val refreshers = mutableListOf<() -> Unit>()
    private val binding get() = _binding!!
    private lateinit var prefs: Prefs

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        state: Bundle?
    ): View {
        _binding = FragmentClockAppearanceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        padForSystemBars(view)
        prefs = Prefs(requireContext())
        refreshers.clear()
        // Same alignment as the home screen.
        binding.preview.gravity = prefs.homeAlignment or Gravity.CENTER_VERTICAL

        val fonts = NoteFont.entries.map { it.sample(requireContext()) to it }
        binding.clockFont.bind(R.string.font, fonts, { NoteFont.of(prefs.clockFont) }) {
            prefs.clockFont = it.key
        }
        binding.dateFont.bind(R.string.font, fonts, { NoteFont.of(prefs.dateFont) }) {
            prefs.dateFont = it.key
        }
        binding.clockWeight.bind(R.string.weight, ClockAppearance.weights, { prefs.clockWeight }) {
            prefs.clockWeight =
                it
        }
        binding.dateWeight.bind(R.string.weight, ClockAppearance.weights, { prefs.dateWeight }) {
            prefs.dateWeight =
                it
        }
        binding.timeFormat.bind(R.string.time_format, ClockAppearance.hourFormats, {
            prefs.clockHourFormat
        }) {
            prefs.clockHourFormat =
                it
        }
        binding.dateFormat.bind(
            R.string.date_format,
            ClockAppearance.dateFormats.mapIndexed {
                    i,
                    f
                ->
                f.first to
                    i
            },
            { prefs.dateFormat }
        ) { prefs.dateFormat = it }
        val clockPercent = { offset: Int ->
            ClockAppearance.sizePercent(requireContext(), R.dimen.time_size, offset)
        }
        val datePercent = { offset: Int ->
            ClockAppearance.sizePercent(requireContext(), R.dimen.text_large, offset)
        }
        binding.clockSize.bind(
            ClockAppearance.sizeOffsets,
            sizeSteps(clockPercent),
            { prefs.clockSizeOffset },
            clockPercent
        ) { prefs.clockSizeOffset = it }
        binding.dateSize.bind(
            ClockAppearance.sizeOffsets,
            sizeSteps(datePercent),
            { prefs.dateSizeOffset },
            datePercent
        ) { prefs.dateSizeOffset = it }
        val spacings = ClockAppearance.letterSpacings
        val spacing = Steps(spacings, 1, 0, suffix = "%")
        binding.clockSpacing.bind(spacings, spacing, { prefs.clockLetterSpacing }) {
            prefs.clockLetterSpacing = it
        }
        binding.dateSpacing.bind(spacings, spacing, { prefs.dateLetterSpacing }) {
            prefs.dateLetterSpacing = it
        }
        val margins = ClockAppearance.margins
        val margin = Steps(margins, 4, 0, suffix = " dp")
        binding.clockMargin.bind(margins, margin, { prefs.clockMargin }) { prefs.clockMargin = it }
        binding.dateMargin.bind(margins, margin, { prefs.dateMargin }) { prefs.dateMargin = it }
        val gaps = ClockAppearance.gaps
        val gap = Steps(gaps, 2, 0, suffix = " dp")
        binding.lineGap.bind(gaps, gap, { prefs.clockDateGap }) { prefs.clockDateGap = it }

        binding.reset.setOnClickListener {
            prefs.clockFont = SAME_AS_APP_FONT
            prefs.dateFont = SAME_AS_APP_FONT
            prefs.clockWeight = 500
            prefs.dateWeight = 500
            prefs.clockSizeOffset = 0
            prefs.dateSizeOffset = 0
            prefs.clockHourFormat = 0
            prefs.dateFormat = 0
            prefs.clockLetterSpacing = 0
            prefs.dateLetterSpacing = 0
            prefs.clockDateGap = 0
            prefs.clockMargin = 0
            prefs.dateMargin = 0
            refresh()
        }
        refresh()
    }

    /** Re-reads every value from [Prefs] into the preview, summaries and number rows. */
    private fun refresh() {
        ClockAppearance.apply(requireContext(), binding.previewClock, binding.previewDate, prefs)
        binding.previewDate.text = ClockAppearance.formatDate(prefs)
        refreshers.forEach { it() }
    }

    /** A settings row: [this] is its summary, the row opens a single-choice dialog. */
    private fun <T> TextView.bind(
        title: Int,
        options: List<Pair<CharSequence, T>>,
        current: () -> T,
        save: (T) -> Unit
    ) {
        refreshers += { text = options.firstOrNull { it.second == current() }?.first?.toString() }
        (parent as View).setOnClickListener {
            showChoices(getString(title), options, current()) {
                save(it)
                refresh()
            }
        }
    }

    /** The sizes in percent, for typing; [percent] maps a saved offset to one. */
    private fun sizeSteps(percent: (Int) -> Int): Steps {
        val offsets = ClockAppearance.sizeOffsets
        return Steps(percent(offsets.first)..percent(offsets.last), 1, 100, suffix = "%")
    }

    private fun SliderRow.bind(
        values: IntRange,
        shown: Steps,
        current: () -> Int,
        toShown: (Int) -> Int = { it },
        save: (Int) -> Unit
    ) {
        refreshers += {
            bind(this@ClockAppearanceFragment, values, shown, current(), toShown) {
                save(it)
                refresh()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
