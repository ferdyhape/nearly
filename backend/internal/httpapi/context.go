package httpapi

import "context"

func contextWithUserID(ctx context.Context, userID string) context.Context {
	return context.WithValue(ctx, userIDContextKey, userID)
}

// userIDFromContext returns the user id requireAuth placed in the context.
// It is only called from handlers requireAuth wraps, so the value is always
// present.
func userIDFromContext(ctx context.Context) string {
	return ctx.Value(userIDContextKey).(string)
}
