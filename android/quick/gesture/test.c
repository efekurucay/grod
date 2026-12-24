#include <assert.h>
#include "swipe.h"

int main(void) {
    struct swipe s = {0};
    int start[] = {400, 320, 480}, down[] = {672, 512, 592};
    assert(!update(&s, 1, start, 0));
    assert(!update(&s, 2, start, 10));
    assert(!update(&s, 3, start, 20));
    assert(!update(&s, 3, (int[]){500, 592, 672}, 80));
    assert(update(&s, 3, down, 120));
    assert(!update(&s, 3, down, 140));
    assert(!update(&s, 0, start, 160));
    assert(!update(&s, 3, down, 200));
    assert(!update(&s, 3, start, 300));
    assert(!update(&s, 0, start, 350));
    assert(!update(&s, 3, start, 400));
    assert(!update(&s, 3, down, 1300));
    assert(!update(&s, 0, start, 1400));
    assert(!update(&s, 4, start, 1500));
    assert(!update(&s, 3, start, 1550));
    assert(!update(&s, 3, down, 1650));
}
