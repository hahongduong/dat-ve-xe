-- DOC TRANG THAI cac ghe: tra ve mang phang [sold1, held1, sold2, held2, ...]
local out = {}
for _, key in ipairs(KEYS) do
  local all = redis.call('HGETALL', key)
  local sold, held = 0, 0
  for j = 1, #all, 2 do
    local v = tonumber(all[j + 1])
    if all[j] == 'sold' then sold = v else held = bit.bor(held, v) end
  end
  table.insert(out, sold)
  table.insert(out, held)
end
return out
