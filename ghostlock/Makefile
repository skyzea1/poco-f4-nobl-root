API ?= 31
PROJECT ?= munch
OUTDIR ?= build/$(PROJECT)/bin
EMBEDDIR ?= build/embed

TARGET_DIR := src/targets/$(PROJECT)
TARGET_HEADER := $(TARGET_DIR)/target.h

ifeq ($(wildcard $(TARGET_HEADER)),)
$(error unknown PROJECT=$(PROJECT), missing $(TARGET_HEADER))
endif

define pick_src
$(if $(wildcard $(TARGET_DIR)/$(1)),$(TARGET_DIR)/$(1),src/$(1))
endef

EMBED_SU := $(EMBEDDIR)/su_daemon_aarch64_pie
PRELOAD := $(OUTDIR)/preload.so
STANDALONE := $(OUTDIR)/munch

CORE_SRCS := \
  $(call pick_src,main.c) \
  $(call pick_src,util.c) \
  $(call pick_src,slide.c) \
  $(call pick_src,fops.c) \
  $(call pick_src,pipe.c) \
  src/root.c
STANDALONE_SRCS := $(CORE_SRCS) src/standalone.c
PRELOAD_SRCS := $(CORE_SRCS) src/preload.c src/su_blob.S src/wallpaper_blob.S

.DEFAULT_GOAL := all

# Android NDK — cloud-portable (Codespace linux-x86_64 + local windows)
# Override via env ANDROID_NDK_HOME / ANDROID_NDK_ROOT
HOST_OS := $(shell uname -s)
NDK_HOST_TAG ?= $(if $(filter Darwin,$(HOST_OS)),darwin-x86_64,linux-x86_64)
ifeq ($(HOST_OS),)
NDK_HOST_TAG := windows-x86_64
endif
DEFAULT_NDK_ROOTS := $(HOME)/.android-ndk-r29 $(HOME)/android-ndk-r29 $(HOME)/.android-ndk ./.android-ndk-r29
NDK_ROOT ?= $(or $(ANDROID_NDK_HOME),$(ANDROID_NDK_ROOT),$(lastword $(sort $(wildcard $(DEFAULT_NDK_ROOTS)))),/d/Android/ndk/25.1.8937393)
NDK_TOOLCHAIN := $(NDK_ROOT)/toolchains/llvm/prebuilt/$(NDK_HOST_TAG)
NDK_CC := $(NDK_TOOLCHAIN)/bin/aarch64-linux-android$(API)-clang
ifeq ($(wildcard $(NDK_CC)),)
NDK_CC := $(NDK_TOOLCHAIN)/bin/aarch64-linux-android$(API)-clang.cmd
endif

# Use NDK compiler
TARGET_CC := $(NDK_CC)
TARGET_FLAGS :=
TARGET_COMMON_LDFLAGS :=
TARGET_PIE_LDFLAGS :=

COMMON_CFLAGS := -O2 -g0 -Wall -Wextra -Isrc
PIE_CFLAGS := -fPIE -pie $(COMMON_CFLAGS)
SO_CFLAGS := -fPIC $(COMMON_CFLAGS)
WARN_CFLAGS := -Wno-unused-parameter -Wno-sign-compare -Wno-unused-function
EXTRA_CFLAGS ?=
TARGET_CFLAGS := -include src/targets/$(PROJECT)/target.h $(EXTRA_CFLAGS)

.PHONY: all preload munch executable clean info

all: preload

preload: $(PRELOAD)

executable: $(STANDALONE)

munch: $(STANDALONE)

$(OUTDIR):
	mkdir -p $@

$(EMBEDDIR):
	mkdir -p $@

$(EMBED_SU): src/su_daemon.c | $(EMBEDDIR)
	$(TARGET_CC) $(TARGET_FLAGS) $(PIE_CFLAGS) $(TARGET_CFLAGS) \
	  $< -o $@

$(PRELOAD): $(PRELOAD_SRCS) $(EMBED_SU) $(TARGET_HEADER) src/offset.h src/common.h | $(OUTDIR)
	$(TARGET_CC) $(TARGET_FLAGS) $(SO_CFLAGS) $(WARN_CFLAGS) $(TARGET_CFLAGS) \
	  $(PRELOAD_SRCS) \
	  -shared -o $@ -pthread
	sha256sum $@
	@echo "[check] preload.so arch:"
	@file $@ | grep -qi aarch64 || (echo "ERROR: preload.so is not aarch64" && file $@ && exit 1)
	@readelf -d $@ 2>/dev/null | grep -q NEEDED || echo "note: no NEEDED entries"

$(STANDALONE): $(STANDALONE_SRCS) src/su_blob.S src/wallpaper_blob.S $(EMBED_SU) $(TARGET_HEADER) src/offset.h src/common.h | $(OUTDIR)
	$(TARGET_CC) $(TARGET_FLAGS) $(PIE_CFLAGS) $(WARN_CFLAGS) $(TARGET_CFLAGS) \
	  $(STANDALONE_SRCS) src/su_blob.S src/wallpaper_blob.S \
	  -o $@ -pthread
	sha256sum $@
	@echo "[check] munch PIE arch:"
	@file $@ | grep -qi aarch64 || (echo "ERROR: munch is not aarch64" && file $@ && exit 1)
	@readelf -h $@ 2>/dev/null | grep -q "Type:.*DYN" || echo "note: not PIE (expected DYN)"

check-tools:
	@test -x "$(NDK_CC)" || test -x "$(NDK_CC).cmd" || { echo "NDK r29 not found: $(NDK_CC) — set ANDROID_NDK_HOME (see .devcontainer/setup-ndk-r29.sh)" >&2; exit 1; }
	@echo "NDK OK: $(NDK_CC)"
	@$(NDK_CC) --version 2>&1 | head -1

info:
	@echo "PROJECT=$(PROJECT)"
	@echo "TARGET_DIR=$(TARGET_DIR)"
	@echo "TARGET_CC=$(TARGET_CC)"
	@echo "TARGET_FLAGS=$(TARGET_FLAGS)"
	@echo "PRELOAD=$(PRELOAD)"
	@echo "STANDALONE=$(STANDALONE)"
	@echo "EMBED_SU=$(EMBED_SU)"
	@echo "CORE_SRCS=$(CORE_SRCS)"
	@echo "STANDALONE_SRCS=$(STANDALONE_SRCS)"

clean:
	rm -rf build
