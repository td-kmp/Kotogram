#include <emscripten.h>
#include <unicode/udata.h>
#include <unicode/utrans.h>

static UTransliterator *transforms[2];

EMSCRIPTEN_KEEPALIVE int translit_init(const void *data) {
    UErrorCode status = U_ZERO_ERROR;
    udata_setCommonData(data, &status);
    if (U_FAILURE(status)) return status;
    static const UChar stripCombiningMarks[] = u"NFD; [:Mn:] Remove; NFC";
    static const UChar toLatin[] = u"Any-Latin";
    transforms[0] = utrans_openU(stripCombiningMarks, -1, UTRANS_FORWARD, NULL, -1, NULL, &status);
    transforms[1] = utrans_openU(toLatin, -1, UTRANS_FORWARD, NULL, -1, NULL, &status);
    return status;
}

EMSCRIPTEN_KEEPALIVE int translit_transform(int transform, UChar *text, int length, int capacity) {
    UErrorCode status = U_ZERO_ERROR;
    int32_t limit = length;
    int32_t textLength = length;
    utrans_transUChars(transforms[transform], text, &textLength, capacity, 0, &limit, &status);
    if (status == U_BUFFER_OVERFLOW_ERROR) return -textLength;
    return U_SUCCESS(status) ? textLength : -1;
}
