-- KIEM TRA truoc khi xac nhan ve (khong ghi gi). Hop le neu:
--   (a) hold cua minh van con, hoac
--   (b) hold da het han nhung chang van trong (khong ai ban/giu).
-- ARGV[1] = mask, ARGV[2] = holdId. Tra ve 0 = ok, i = ghe KEYS[i] da bi nguoi khac lay.
local mask = tonumber(ARGV[1])
local mine = 'h:' .. ARGV[2]
for i, key in ipairs(KEYS) do
  if redis.call('HEXISTS', key, mine) == 0 then
    local all = redis.call('HGETALL', key)
    local occupied = 0
    for j = 1, #all, 2 do occupied = bit.bor(occupied, tonumber(all[j + 1])) end
    if bit.band(occupied, mask) ~= 0 then return i end
  end
end
return 0
