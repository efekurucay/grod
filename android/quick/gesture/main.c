#include <fcntl.h>
#include <linux/input.h>
#include <string.h>
#include <unistd.h>
#include <stdlib.h>
#include "swipe.h"

int main(void) {
    // Huawei P30 Pro, protocol A. Never open a keyboard or grab the input device.
    int fd = open("/dev/input/event4", O_RDONLY | O_CLOEXEC);
    char name[64] = {0};
    if (fd < 0 || ioctl(fd, EVIOCGNAME(sizeof name), name) < 0 ||
        strcmp(name, "input_mt_wrapper") != 0) return 1;

    struct input_event events[64];
    struct swipe state = {0};
    int count = 0, y[3] = {0};
    ssize_t bytes;
    while ((bytes = read(fd, events, sizeof events)) > 0) {
        for (size_t i = 0; i < (size_t)bytes / sizeof *events; i++) {
            const struct input_event *e = &events[i];
            if (e->type == EV_ABS && e->code == ABS_MT_POSITION_Y) {
                if (count < 3) y[count] = e->value;
                count++;
            } else if (e->type == EV_SYN && e->code == SYN_DROPPED) {
                state.blocked = true;
            } else if (e->type == EV_SYN && e->code == SYN_REPORT) {
                int64_t ms = e->time.tv_sec * 1000LL + e->time.tv_usec / 1000;
                if (update(&state, count, y, ms)) {
                    system("/system/bin/am broadcast --user 0 --receiver-registered-only -a dev.grod.quick.SWIPE -p dev.grod.quick");
                }
                count = 0;
            }
        }
    }
    return 1;
}
