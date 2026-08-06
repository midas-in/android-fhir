/*
 * Copyright 2023-2024 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.android.fhir.datacapture.views

import android.os.SystemClock
import android.view.View
import android.widget.Button
import androidx.recyclerview.widget.RecyclerView
import com.google.android.fhir.datacapture.QuestionnaireNavigationUIState
import com.google.android.fhir.datacapture.QuestionnaireNavigationViewUIState
import com.google.android.fhir.datacapture.R

class NavigationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

  fun bind(questionnaireNavigationUIState: QuestionnaireNavigationUIState) {
    itemView
      .findViewById<Button>(R.id.cancel_questionnaire)
      .updateState(questionnaireNavigationUIState.navCancel)
    itemView
      .findViewById<Button>(R.id.pagination_previous_button)
      .updateState(questionnaireNavigationUIState.navPrevious)
    itemView
      .findViewById<Button>(R.id.pagination_next_button)
      .updateState(questionnaireNavigationUIState.navNext)
    itemView
      .findViewById<Button>(R.id.review_mode_button)
      .updateState(questionnaireNavigationUIState.navReview)
    itemView
      .findViewById<Button>(R.id.submit_questionnaire)
      // Submit is the only one that greys out on click: it is the only action whose work continues
      // after this screen hands over (the client extracts and saves for seconds), so it is the only
      // one where a still-lit button invites the taps that used to register a case twice. The others
      // rely on the debounce alone — disabling them would strand any button whose action does not
      // cause a rebind, Cancel being the obvious one.
      .updateState(questionnaireNavigationUIState.navSubmit, disableOnClick = true)
  }

  private fun Button.updateState(
    navigationViewState: QuestionnaireNavigationViewUIState,
    disableOnClick: Boolean = false,
  ) {
    when (navigationViewState) {
      is QuestionnaireNavigationViewUIState.Enabled -> {
        visibility = View.VISIBLE
        // Re-enabled on every bind. A new navigation state means the previous action finished (the
        // page turned, review mode toggled, validation came back), which is exactly when the button
        // should become live again.
        isEnabled = true
        if (navigationViewState.labelText.isNullOrBlank().not() && this is Button) {
          text = navigationViewState.labelText
        }
        setDebouncedOnClickListener(disableOnClick) { navigationViewState.onClickAction() }
      }
      QuestionnaireNavigationViewUIState.Hidden -> {
        visibility = View.GONE
      }
    }
  }

  /**
   * Swallows repeat taps within [DEBOUNCE_INTERVAL_MS].
   *
   * A tap burst is delivered as several click events in quick succession, and none of these actions
   * are idempotent — two "next" taps skip a page, two "submit" taps used to submit twice. The window
   * is deliberately short: it only has to absorb an accidental double-tap. Anything that needs to
   * stay blocked for as long as real work is running is held by state instead
   * (`QuestionnaireViewModel.submissionInProgress`), because that duration is not knowable here.
   */
  private fun Button.setDebouncedOnClickListener(disableOnClick: Boolean, onClick: () -> Unit) {
    var lastClickMs = 0L
    setOnClickListener {
      val now = SystemClock.elapsedRealtime()
      if (now - lastClickMs < DEBOUNCE_INTERVAL_MS) return@setOnClickListener
      lastClickMs = now
      if (disableOnClick) isEnabled = false
      onClick()
    }
  }

  private companion object {
    /** Long enough to absorb a double-tap, short enough never to feel like a stuck button. */
    const val DEBOUNCE_INTERVAL_MS = 500L
  }
}
