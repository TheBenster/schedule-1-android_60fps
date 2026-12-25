#include "../repacker/src/s1_shader_disk_cache.h"
#include <cassert>
int main(int argc, char** argv) {
    using namespace s1repack::shader_disk;
    assert(argc == 2);
    Work work{{42,{}},{7,{}}};
    Slots slots(2);
    save(argv[1], {{7,{1,2},{3,4},true}});
    load(argv[1], work, slots);
    assert(!slots[0].ok && slots[1].ok && slots[1].vs_spv[1] == 4);
    std::filesystem::resize_file(argv[1], 42);
    Slots retry(2);
    load(argv[1], work, retry);
    assert(!retry[1].ok);
}
