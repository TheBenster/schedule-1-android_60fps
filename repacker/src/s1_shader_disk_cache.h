#pragma once
#include <cstdint>
#include <filesystem>
#include <fstream>
#include <unordered_map>
#include <vector>

// Local conversion cache only. Bump the format when the remapping or encoder changes.
namespace s1repack {
struct ConvertedShader {
    uint64_t hash = 0;
    std::vector<uint8_t> smolv;
    std::vector<uint32_t> vs_spv;
    bool ok = false;
};

namespace shader_disk {
using Work = std::vector<std::pair<uint64_t, std::vector<uint8_t>>>;
using Slots = std::vector<ConvertedShader>;
constexpr uint64_t version = 1;
constexpr uint64_t limit = 384ull << 20;

inline uint64_t checksum(const ConvertedShader& s) {
    uint64_t value = s.hash;
    for (auto b : s.smolv) value = (value ^ b) * 1099511628211ULL;
    for (auto w : s.vs_spv) value = (value ^ w) * 1099511628211ULL;
    return value;
}

inline void load(const std::filesystem::path& path, const Work& work, Slots& slots) {
    std::ifstream input(path, std::ios::binary);
    uint64_t format;
    if (!input.read(reinterpret_cast<char*>(&format), sizeof format) || format != version) return;
    std::unordered_map<uint64_t,size_t> index;
    for (size_t i = 0; i < work.size(); ++i) index.emplace(work[i].first, i);
    uint64_t remaining = limit;
    uint64_t fields[4];
    while (input.read(reinterpret_cast<char*>(fields), sizeof fields)) {
        auto [key, bytes, words, expected] = fields;
        if (!bytes || bytes > (8u<<20) || words > (2u<<20)) break;
        uint64_t cost = sizeof fields + bytes + 4*words;
        if (cost > remaining) break;
        remaining -= cost;
        auto pos = index.find(key);
        if (pos == index.end()) {
            input.seekg(bytes + 4*words, std::ios::cur);
            continue;
        }
        ConvertedShader slot;
        slot.hash = key;
        slot.smolv.resize(bytes);
        slot.vs_spv.resize(words);
        if (!input.read(reinterpret_cast<char*>(slot.smolv.data()), bytes)) break;
        if (words && !input.read(reinterpret_cast<char*>(slot.vs_spv.data()), words*4)) break;
        if (checksum(slot) != expected) continue;
        slot.ok = true;
        slots[pos->second] = std::move(slot);
    }
}

inline void save(const std::filesystem::path& path, const Slots& slots) {
    namespace fs = std::filesystem;
    auto temp = path;
    temp += ".part";
    std::ofstream out(temp, std::ios::binary | std::ios::trunc);
    if (!out) return;
    out.write(reinterpret_cast<const char*>(&version), sizeof version);
    uint64_t remaining = limit;
    for (const auto& slot : slots) {
        if (!slot.ok || slot.smolv.empty()) continue;
        uint64_t fields[] = {slot.hash, slot.smolv.size(), slot.vs_spv.size(), checksum(slot)};
        uint64_t cost = sizeof fields + fields[1] + fields[2]*4;
        if (cost > remaining || !out) break;
        remaining -= cost;
        out.write(reinterpret_cast<const char*>(fields), sizeof fields);
        out.write(reinterpret_cast<const char*>(slot.smolv.data()), fields[1]);
        if (fields[2]) out.write(reinterpret_cast<const char*>(slot.vs_spv.data()), fields[2]*4);
    }
    out.close();
    std::error_code ec;
    if (out) fs::rename(temp, path, ec);
    if (!out || ec) fs::remove(temp, ec);
}
}
}
