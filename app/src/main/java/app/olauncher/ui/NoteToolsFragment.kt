package app.olauncher.ui

import android.annotation.SuppressLint
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.InsetDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isInvisible
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.olauncher.R
import app.olauncher.data.Prefs
import app.olauncher.databinding.AdapterNoteToolBinding
import app.olauncher.databinding.FragmentNoteToolsBinding
import app.olauncher.helper.NoteTool
import app.olauncher.helper.NoteTools
import app.olauncher.helper.dpToPx
import app.olauncher.helper.getColorFromAttr

/** Switches the note's toolbar buttons on and off and orders them; every change is saved immediately. */
class NoteToolsFragment : BaseFragment() {
    private lateinit var prefs: Prefs
    private lateinit var items: MutableList<NoteTools.Item>
    private val adapter = ToolAdapter()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        state: Bundle?
    ): View {
        prefs = Prefs(requireContext())
        items = NoteTools.parse(prefs.noteTools).toMutableList()
        val binding = FragmentNoteToolsBinding.inflate(inflater, container, false)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { root, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            root.updatePadding(top = bars.top, bottom = bars.bottom)
            insets
        }
        binding.noteTools.layoutManager = LinearLayoutManager(requireContext())
        binding.noteTools.adapter = adapter
        dragHelper.attachToRecyclerView(binding.noteTools)
        binding.reset.setOnClickListener {
            prefs.noteTools = ""
            items = NoteTools.parse("").toMutableList()
            adapter.notifyItemRangeChanged(0, items.size)
        }
        return binding.root
    }

    private fun save() {
        prefs.noteTools = NoteTools.format(items)
    }

    /** False when [to] is outside the list or is the place of the pinned undo. */
    private fun move(from: Int, to: Int): Boolean {
        if (from !in 1..items.lastIndex || to !in 1..items.lastIndex) return false
        items.add(to, items.removeAt(from))
        adapter.notifyItemMoved(from, to)
        save()
        return true
    }

    private val dragHelper = ItemTouchHelper(object : ItemTouchHelper.Callback() {
        override fun getMovementFlags(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder
        ): Int {
            val pinned = viewHolder.bindingAdapterPosition == 0
            val directions = ItemTouchHelper.UP or ItemTouchHelper.DOWN
            return makeMovementFlags(if (pinned) 0 else directions, 0)
        }

        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder
        ) = move(viewHolder.bindingAdapterPosition, target.bindingAdapterPosition)

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit

        // Rows are see-through; the dragged one gets a background so the text below doesn't mix with it.
        override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
            super.onSelectedChanged(viewHolder, actionState)
            val row = viewHolder?.itemView ?: return
            val color = ColorDrawable(row.context.getColorFromAttr(R.attr.primaryInverseColor))
            // Narrower than the card, so its outline stays visible
            row.background = InsetDrawable(color, 2.dpToPx(), 0, 2.dpToPx(), 0)
        }

        override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
            super.clearView(recyclerView, viewHolder)
            (viewHolder as ToolHolder).restoreBackground()
        }
    })

    private inner class ToolHolder(val row: AdapterNoteToolBinding) :
        RecyclerView.ViewHolder(row.root) {
        private val background = row.root.background

        fun restoreBackground() {
            row.root.background = background
        }
    }

    private inner class ToolAdapter : RecyclerView.Adapter<ToolHolder>() {
        override fun getItemCount() = items.size

        @SuppressLint("ClickableViewAccessibility") // dragging has its own TalkBack actions
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ToolHolder {
            val row =
                AdapterNoteToolBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            val holder = ToolHolder(row)
            row.root.setOnClickListener {
                val position = holder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val item = items[position]
                items[position] = item.copy(enabled = !item.enabled)
                row.toggle.isChecked = !item.enabled
                save()
            }
            row.handle.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) dragHelper.startDrag(holder)
                false
            }
            addMoveAction(holder, R.string.move_up, -1)
            addMoveAction(holder, R.string.move_down, 1)
            return holder
        }

        override fun onBindViewHolder(holder: ToolHolder, position: Int) {
            val (tool, enabled) = items[position]
            holder.row.icon.setImageResource(tool.icon)
            holder.row.title.setText(tool.label)
            holder.row.toggle.isChecked = enabled
            holder.row.handle.isInvisible = tool == NoteTool.UNDO
        }

        private fun addMoveAction(holder: ToolHolder, label: Int, step: Int) {
            ViewCompat.addAccessibilityAction(holder.row.root, getString(label)) { _, _ ->
                val from = holder.bindingAdapterPosition
                move(from, from + step)
            }
        }
    }
}
