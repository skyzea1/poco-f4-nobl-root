/* Standalone entry point for ghostlock exploit -- staged flags forwarded */
#include "common.h"

extern int run_exploit(int argc, char **argv);

int main(int argc, char *argv[]) {
    return run_exploit(argc, argv);
}
