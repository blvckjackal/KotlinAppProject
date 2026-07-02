package vcmsa.projects.wilproject

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch
import android.widget.Toast

class NotesFront : AppCompatActivity() {

    private lateinit var adapter: NotesAdapter
    private lateinit var viewModel: NoteViewModel
    private lateinit var sessionManager: SessionManager
    private lateinit var bottomNavigation: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_notes_front)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize bottom navigation
        bottomNavigation = findViewById(R.id.bottom_navigation) // Make sure this ID matches your XML
        setupBottomNavigation()

        // getDatabase
        val database = EddieDatabase.getDatabase(applicationContext)

        sessionManager = SessionManager(this)

        viewModel = ViewModelProvider(
            this,
            NoteViewModel.provideFactory(database.notesDao(), sessionManager)
        )[NoteViewModel::class.java]

        setupRecyclerView()
        setupClickListeners()
        observeNotes()
    }

    private fun setupBottomNavigation() {
        // Set the selected item after bottomNavigation is initialized
        bottomNavigation.selectedItemId = R.id.btnNotes

        bottomNavigation.setOnNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.btnHome -> {
                    // Navigate to HomePage
                    val intent = Intent(this, HomePage::class.java)
                    startActivity(intent)
                    finish() // Close current activity to avoid back stack issues
                    true
                }
                R.id.btnCalendar -> {
                    // Navigate to Calendar
                    val intent = Intent(this, CalenderFront::class.java)
                    startActivity(intent)
                    finish()
                    true
                }
                R.id.btnAI -> {
                    // Navigate to Notes
                    val intent = Intent(this, ChatHistory::class.java)
                    startActivity(intent)
                    finish()
                    true
                }
                R.id.btnTextbook -> {
                    // Navigate to Textbook or show coming soon
                    Toast.makeText(this, "Textbook feature coming soon!", Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.btnNotes -> {
                    // Already on Notes page, do nothing or refresh if needed
                    true
                }
                else -> false
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = NotesAdapter(
            onNoteClick = { note ->
                val intent = Intent(this, NotesUpdate::class.java).apply {
                    putExtra("NOTE_ID", note.noteId)
                }
                startActivity(intent)
            },
            onNoteDelete = { note ->
                viewModel.onEvent(NotesEvent.deleteNotes(note))
            }
        )

        findViewById<RecyclerView>(R.id.recyclerView).apply {
            layoutManager = LinearLayoutManager(this@NotesFront)
            adapter = this@NotesFront.adapter
        }
    }

    private fun setupClickListeners() {
        findViewById<FloatingActionButton>(R.id.floatingId).setOnClickListener {
            startActivity(Intent(this, NotesAdd::class.java))
        }
    }

    private fun observeNotes() {
        val userId = sessionManager.getUserId() ?: ""
        if (userId.isBlank()) return

        lifecycleScope.launch {
            val database = EddieDatabase.getDatabase(applicationContext)
            database.notesDao().getNotesByUserId(userId).collect { notes ->
                adapter.submitList(notes)
                // Log to see if notes are being loaded
                println("Loaded ${notes.size} notes for user $userId")
            }
        }
    }
}