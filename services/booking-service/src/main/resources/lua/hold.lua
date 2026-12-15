-- GIU GHE (all-or-nothing cho nhieu ghe)
-- KEYS[i] = seat:{tripId}:{seatNo}  (hash: "sold" -> mask da ban, "h:<holdId>" -> mask dang giu, co TTL rieng)
-- ARGV[1] = mask cac chang can giu, ARGV[2] = holdId, ARGV[3] = ttl (giay)
-- Tra ve 0 neu thanh cong, i (>0) neu ghe KEYS[i] bi trung chang.
-- Atomic vi Redis chay Lua don luong: khong request nao chen vao giua buoc kiem tra va buoc ghi.
local mask = tonumber(ARGV[1])
for i, key in ipairs(KEYS) do
  local vals = redis.call('HVALS', key)          -- field het han (HEXPIRE) tu dong bien mat
  local occupied = 0
  for _, v in ipairs(vals) do occupied = bit.bor(occupied, tonumber(v)) end
  if bit.band(occupied, mask) ~= 0 then return i end
end
local field = 'h:' .. ARGV[2]
for _, key in ipairs(KEYS) do
  redis.call('HSET', key, field, mask)
  redis.call('HEXPIRE', key, tonumber(ARGV[3]), 'FIELDS', 1, field)
end
return 0
