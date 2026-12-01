package ml.docilealligator.infinityforreddit.customviews

import ml.docilealligator.infinityforreddit.customviews.GallerySwipe.Action
import ml.docilealligator.infinityforreddit.customviews.MediaSwipeDetector.Direction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GallerySwipeTest {

    private fun vertical(direction: Direction, atStart: Boolean = false, atEnd: Boolean = false) =
        GallerySwipe.actionFor(direction, true, atStart, atEnd, false)

    private fun sideways(
        direction: Direction,
        atStart: Boolean = false,
        atEnd: Boolean = false,
        dragDismisses: Boolean = true,
    ) = GallerySwipe.actionFor(direction, false, atStart, atEnd, dragDismisses)

    @Test
    fun `a drag is read in all four directions`() {
        assertEquals(Direction.LEFT, MediaSwipeDetector.directionOf(-100f, 10f, 80f))
        assertEquals(Direction.RIGHT, MediaSwipeDetector.directionOf(100f, 10f, 80f))
        assertEquals(Direction.UP, MediaSwipeDetector.directionOf(10f, -100f, 80f))
        assertEquals(Direction.DOWN, MediaSwipeDetector.directionOf(10f, 100f, 80f))
        assertNull(MediaSwipeDetector.directionOf(90f, 90f, 80f))
        assertNull(MediaSwipeDetector.directionOf(0f, 40f, 80f))
    }

    @Test
    fun `vertical swiping changes the item`() {
        assertEquals(Action.NEXT, vertical(Direction.UP))
        assertEquals(Action.NEXT, vertical(Direction.UP, atStart = true))
        assertEquals(Action.PREVIOUS, vertical(Direction.DOWN))
        assertEquals(Action.PREVIOUS, vertical(Direction.DOWN, atEnd = true))
    }

    @Test
    fun `vertical swiping opens the comments only past the last item`() {
        assertEquals(Action.COMMENTS, vertical(Direction.UP, atEnd = true))
        assertEquals(Action.NONE, vertical(Direction.DOWN, atStart = true))
    }

    @Test
    fun `vertical swiping opens the comments on a swipe left from any item`() {
        assertEquals(Action.COMMENTS, vertical(Direction.LEFT))
        assertEquals(Action.COMMENTS, vertical(Direction.LEFT, atStart = true))
        assertEquals(Action.COMMENTS, vertical(Direction.LEFT, atEnd = true))
    }

    @Test
    fun `vertical swiping closes on a swipe right from any item`() {
        assertEquals(Action.CLOSE, vertical(Direction.RIGHT))
        assertEquals(Action.CLOSE, vertical(Direction.RIGHT, atStart = true))
        assertEquals(Action.CLOSE, vertical(Direction.RIGHT, atEnd = true))
    }

    @Test
    fun `sideways swiping closes before the first item and opens the comments past the last`() {
        assertEquals(Action.CLOSE, sideways(Direction.RIGHT, atStart = true))
        assertEquals(Action.NONE, sideways(Direction.RIGHT))
        assertEquals(Action.COMMENTS, sideways(Direction.LEFT, atEnd = true))
        assertEquals(Action.NONE, sideways(Direction.LEFT))
    }

    @Test
    fun `sideways swiping opens the comments on a swipe up only if nothing else handles it`() {
        assertEquals(Action.NONE, sideways(Direction.UP))
        assertEquals(Action.COMMENTS, sideways(Direction.UP, dragDismisses = false))
        assertEquals(Action.NONE, sideways(Direction.DOWN, dragDismisses = false))
    }
}
