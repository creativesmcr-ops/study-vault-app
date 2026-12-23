// Add inside ACTION_STOP branch after computing mins & startWall:
val existingJson = prefs.getString(KEY_PENDING_JSON, "[]") ?: "[]"
val student = prefs.getString("active_student", "Student") ?: "Student"
val subject = prefs.getString("active_subject", "Mathematics") ?: "Mathematics"
val dateStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
val entry = """{"id":"w_${startWall}","student":"$student","subject":"$subject","date":"$dateStr","minutes":$mins}"""
val updatedJson = if (existingJson == "[]") "[$entry]" else existingJson.dropLast(1) + ",$entry]"
prefs.edit().putString(KEY_PENDING_JSON, updatedJson).apply()
