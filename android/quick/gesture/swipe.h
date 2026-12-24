#pragma once
#include <stdbool.h>
#include <stdint.h>

struct swipe {
    int start[3];
    int64_t since;
    bool tracking, blocked;
};

// Compare vertical ranks so contact order within a frame does not matter.
static bool update(struct swipe *s, int count, int y[3], int64_t ms) {
    if (!count) {
        *s = (struct swipe){0};
        return false;
    }
    if (count > 3 || (s->tracking && count != 3)) s->blocked = true;
    if (count != 3 || s->blocked) return false;
    for (int i = 1; i < 3; i++) {
        for (int j = i; j > 0 && y[j] < y[j-1]; j--) {
            int tmp = y[j];
            y[j] = y[j-1];
            y[j-1] = tmp;
        }
    }
    if (!s->tracking) {
        s->tracking = true;
        s->since = ms;
        for (int i = 0; i < 3; i++) s->start[i] = y[i];
        return false;
    }
    if (ms - s->since > 800) s->blocked = true;
    for (int i = 0; i < 3; i++) {
        if (y[i] < s->start[i] - 60) s->blocked = true;
        if (y[i] < s->start[i] + 192) return false;
    }
    if (s->blocked) return false;
    s->blocked = true;
    return true;
}
