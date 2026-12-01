package ml.docilealligator.infinityforreddit.customviews

import ml.docilealligator.infinityforreddit.customviews.MediaSwipeDetector.Direction

/** What a swipe on the full-screen gallery does. */
object GallerySwipe {

    enum class Action { NONE, NEXT, PREVIOUS, CLOSE, COMMENTS }

    /**
     * With [vertical] swiping, up and down change the item, a swipe right closes the gallery and a
     * swipe left opens the comments from any item. Without it the pager changes the item sideways by itself, a swipe right on the first
     * item closes, and [dragDismisses] says another view already handles up and down.
     *
     * Either way, swiping on past the last item opens the comments. [atStart] and [atEnd] are where
     * the gallery stood as the finger went down.
     */
    @JvmStatic
    fun actionFor(
        direction: Direction,
        vertical: Boolean,
        atStart: Boolean,
        atEnd: Boolean,
        dragDismisses: Boolean,
    ): Action = if (vertical) {
        when (direction) {
            Direction.LEFT -> Action.COMMENTS
            Direction.RIGHT -> Action.CLOSE
            Direction.UP -> if (atEnd) Action.COMMENTS else Action.NEXT
            Direction.DOWN -> if (atStart) Action.NONE else Action.PREVIOUS
        }
    } else {
        when (direction) {
            Direction.RIGHT -> if (atStart) Action.CLOSE else Action.NONE
            Direction.LEFT -> if (atEnd) Action.COMMENTS else Action.NONE
            Direction.UP -> if (dragDismisses) Action.NONE else Action.COMMENTS
            Direction.DOWN -> Action.NONE
        }
    }
}
