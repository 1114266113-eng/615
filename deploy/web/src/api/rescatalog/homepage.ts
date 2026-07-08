import request from '@/utils/http'

export function getHomePageData() {
  return request.get({
    url: `/data/HomePageData.json`
  })
}

