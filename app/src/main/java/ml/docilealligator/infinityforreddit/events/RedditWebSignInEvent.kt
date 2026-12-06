package ml.docilealligator.infinityforreddit.events

/**
 * [accountName] has just signed in to reddit.com in
 * [ml.docilealligator.infinityforreddit.activities.RedditWebSignInActivity], so a Popular feed that
 * stopped for want of that sign-in can load again.
 */
class RedditWebSignInEvent(@JvmField val accountName: String)
