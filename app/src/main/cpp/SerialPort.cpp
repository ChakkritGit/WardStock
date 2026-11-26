#include <jni.h>
#include <string>
#include <fcntl.h>
#include <unistd.h>
#include <termios.h>
#include <android/log.h>
#include <cerrno>

#define TAG "SerialPortJNI"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)

extern "C"
JNIEXPORT jint JNICALL
Java_com_thanes_wardstock_services_usb_SerialPortJNI_openPort(
        JNIEnv *env,
        jobject,
        jstring devicePath_,
        jint baudRate) {

    const char *devicePath = env->GetStringUTFChars(devicePath_, nullptr);

    int fd = open(devicePath, O_RDWR | O_NOCTTY | O_NDELAY);
    if (fd < 0) {
        LOGE("Failed to open device %s: %s", devicePath, strerror(errno));
        env->ReleaseStringUTFChars(devicePath_, devicePath);
        return -1;
    }

    struct termios options{};
    if (tcgetattr(fd, &options) != 0) {
        LOGE("tcgetattr failed for %s: %s", devicePath, strerror(errno));
        close(fd);
        env->ReleaseStringUTFChars(devicePath_, devicePath);
        return -1;
    }

    speed_t speed;
    switch (baudRate) {
        case 9600:
            speed = B9600;
            break;
        case 19200:
            speed = B19200;
            break;
        case 38400:
            speed = B38400;
            break;
        case 57600:
            speed = B57600;
            break;
        case 115200:
            speed = B115200;
            break;
        default:
            LOGE("Unsupported baud rate: %d for device %s", baudRate, devicePath);
            close(fd);
            env->ReleaseStringUTFChars(devicePath_, devicePath);
            return -1;
    }
    cfsetispeed(&options, speed);
    cfsetospeed(&options, speed);

    options.c_cflag &= ~CSIZE;
    options.c_cflag |= CS8;
    options.c_cflag &= ~PARENB;
    options.c_cflag &= ~CSTOPB;
    options.c_cflag |= CREAD | CLOCAL;
    options.c_iflag &= ~(IXON | IXOFF | IXANY);
    options.c_lflag &= ~(ICANON | ECHO | ECHOE | ISIG);
    options.c_oflag &= ~OPOST;

    tcflush(fd, TCIOFLUSH);
    if (tcsetattr(fd, TCSANOW, &options) != 0) {
        LOGE("tcsetattr failed for %s: %s", devicePath, strerror(errno));
        close(fd);
        env->ReleaseStringUTFChars(devicePath_, devicePath);
        return -1;
    }

    LOGI("Successfully opened and configured: %s with fd=%d", devicePath, fd);
    env->ReleaseStringUTFChars(devicePath_, devicePath);

    return (jint) fd;
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_thanes_wardstock_services_usb_SerialPortJNI_readBytes(
        JNIEnv *env,
        jobject,
        jint fd,
        jbyteArray buffer,
        jint length) {

    if (fd < 0) return -1;
    jbyte *buf = env->GetByteArrayElements(buffer, nullptr);
    ssize_t bytesRead = read(fd, buf, length);
    env->ReleaseByteArrayElements(buffer, buf, 0);

    if (bytesRead < 0 &&
        errno != EAGAIN) {
        LOGE("Read failed on fd=%d: %s", fd, strerror(errno));
        return -1;
    }
    return (jint) (bytesRead > 0 ? bytesRead : 0);
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_thanes_wardstock_services_usb_SerialPortJNI_writeBytes(
        JNIEnv *env,
        jobject,
        jint fd,
        jbyteArray data) {

    if (fd < 0) return -1;
    jsize length = env->GetArrayLength(data);
    jbyte *buf = env->GetByteArrayElements(data, nullptr);
    ssize_t bytesWritten = write(fd, buf, length);
    env->ReleaseByteArrayElements(data, buf, JNI_ABORT);

    if (bytesWritten < 0) {
        LOGE("Write failed on fd=%d: %s", fd, strerror(errno));
        return -1;
    }
    return (jint) bytesWritten;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thanes_wardstock_services_usb_SerialPortJNI_closePort(
        JNIEnv *env,
        jobject,
        jint fd) {
    if (fd >= 0) {
        close(fd);
        LOGI("Port with fd=%d closed.", fd);
    }
}
